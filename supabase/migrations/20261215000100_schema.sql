-- Reclamos: tipos, tablas e índices (plan v1.3, sección 9 “Modelo de datos y seguridad”).

create extension if not exists postgis with schema extensions;

create type public.claim_status as enum
  ('RECIBIDO', 'ASIGNADO', 'EN_CURSO', 'EN_ESPERA', 'DERIVADO', 'RESUELTO', 'RECHAZADO', 'REABIERTO');
create type public.claim_severity as enum ('BAJA', 'MEDIA', 'ALTA');
create type public.staff_role as enum ('AGENTE', 'SUPERVISOR', 'MESA_ENTRADAS', 'ADMIN');

-- Configuración editable desde Gestión (nada de esto vive en el código).

create table public.areas (
  id     int primary key,
  name   text not null unique,
  active boolean not null default true
);

create table public.claim_types (
  id                       int primary key,
  code                     text not null unique,            -- LUMINARIA, BACHE…: estable para la app
  name                     text not null,
  icon                     text,
  default_area_id          int not null references public.areas,
  needs_triage             boolean not null default false, -- “Otros” queda en RECIBIDO para mesa de entradas
  first_response_hours     int not null check (first_response_hours > 0),
  -- Plazo base de resolución: en días hábiles o en horas corridas (animales sueltos: 24 h).
  -- Sin ninguno de los dos (“Otros”), el plazo lo fija el área al asignarlo.
  resolution_business_days int check (resolution_business_days > 0),
  resolution_hours         int check (resolution_hours > 0),
  photo_required           boolean not null default false,
  allowed_severities       public.claim_severity[] not null default '{BAJA,MEDIA,ALTA}',
  severity_help            jsonb not null default '{}',    -- {"BAJA": "…", "MEDIA": "…", "ALTA": "…"}
  description_hint         text,
  urgent_action            text,                           -- medida inmediata si es ALTA
  sort_order               int not null default 0,
  active                   boolean not null default true,
  check (resolution_business_days is null or resolution_hours is null),
  check (cardinality(allowed_severities) > 0)
);

create table public.severity_rules (
  severity                      public.claim_severity primary key,
  first_response_hours_override int,              -- 2 para ALTA; null = la del tipo × factor
  first_response_factor         numeric not null, -- 2.0 BAJA, 1.0 MEDIA
  resolution_factor             numeric not null, -- 1.5 / 1.0 / 0.5
  mitigation_hours              int               -- 24 para ALTA (“Zona asegurada”)
);

-- Feriados nacionales (ArgentinaDatos): los plazos corren en días hábiles.
create table public.holidays (
  day  date primary key,
  name text not null
);

create table public.staff (
  user_id uuid primary key references auth.users on delete cascade,
  area_id int references public.areas,          -- null para mesa de entradas y admin
  role    public.staff_role not null,
  active  boolean not null default true,
  check (role in ('MESA_ENTRADAS', 'ADMIN') or area_id is not null)
);

-- Numeración R-AAAA-NNNNNN por año.
create table public.claim_code_counters (
  year int primary key,
  last int not null
);

create table public.claims (
  id                    uuid primary key default gen_random_uuid(),
  code                  text unique not null,
  citizen_id            uuid not null references auth.users,
  type_id               int not null references public.claim_types,
  area_id               int references public.areas,
  assignee_id           uuid references auth.users,
  description           text not null check (char_length(btrim(description)) between 10 and 500),
  location              extensions.geography(point, 4326) not null,
  address               text,
  reference             text check (char_length(reference) <= 200),
  contact               text check (char_length(contact) <= 120),
  status                public.claim_status not null default 'RECIBIDO',
  reported_severity     public.claim_severity not null,  -- la que eligió el vecino
  severity              public.claim_severity not null,  -- la vigente
  severity_confirmed    boolean not null default false,
  first_response_due_at timestamptz,
  due_at                timestamptz,
  mitigation_due_at     timestamptz,                     -- solo ALTA
  mitigated_at          timestamptz,
  first_response_at     timestamptz,
  paused_at             timestamptz,                     -- EN_ESPERA detiene el reloj
  resolved_at           timestamptz,
  rating                smallint check (rating between 1 and 5),
  created_at            timestamptz not null default now(),
  updated_at            timestamptz not null default now()
);

create index claims_location_idx on public.claims using gist (location);
create index claims_citizen_idx on public.claims (citizen_id, created_at desc);
create index claims_area_status_idx on public.claims (area_id, status);
create index claims_type_status_idx on public.claims (type_id, status);

create table public.claim_photos (
  id         bigint generated always as identity primary key,
  claim_id   uuid not null references public.claims on delete cascade,
  path       text not null unique,                        -- {usuario}/{reclamo}/{n}.jpg en el bucket
  kind       text not null check (kind in ('VECINO', 'CIERRE', 'MITIGACION')),
  created_at timestamptz not null default now()
);

create index claim_photos_claim_idx on public.claim_photos (claim_id);

-- Vecinos que se suman a un reclamo existente en lugar de duplicarlo.
create table public.claim_followers (
  claim_id          uuid not null references public.claims on delete cascade,
  user_id           uuid not null references auth.users on delete cascade,
  reported_severity public.claim_severity,                -- si marca una mayor, la bandeja lo señala
  created_at        timestamptz not null default now(),
  primary key (claim_id, user_id)
);

create index claim_followers_user_idx on public.claim_followers (user_id);

create table public.claim_events (
  id            bigint generated always as identity primary key,
  claim_id      uuid not null references public.claims on delete cascade,
  kind          text not null check (kind in ('STATUS', 'SEVERITY', 'MITIGATED', 'NOTE')),
  from_status   public.claim_status,
  to_status     public.claim_status,
  from_severity public.claim_severity,
  to_severity   public.claim_severity,
  area_id       int references public.areas,
  actor_id      uuid,
  public_note   text,
  internal_note text,
  created_at    timestamptz not null default now()
);

create index claim_events_claim_idx on public.claim_events (claim_id, created_at);

create table public.device_tokens (
  token      text primary key,
  user_id    uuid not null references auth.users on delete cascade,
  app        text not null check (app in ('VECINO', 'GESTION')),
  updated_at timestamptz not null default now()
);

create index device_tokens_user_idx on public.device_tokens (user_id);
