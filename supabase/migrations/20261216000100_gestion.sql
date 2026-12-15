-- VSCL Gestión: lo que necesita el personal municipal para trabajar los reclamos.
-- Vistas filtradas por área, acciones (asignar, nota, zona asegurada, resolver con foto),
-- alertas de vencimiento con pg_cron y métricas del tablero.

alter table public.staff add column display_name text not null default '';

-- ---------------------------------------------------------------------------
-- Perfil y equipo
-- ---------------------------------------------------------------------------

-- Quién soy en Gestión. Vacío si el usuario no es personal activo (la app lo trata como “sin acceso”).
create or replace function public.my_staff_profile()
returns table (user_id uuid, display_name text, role public.staff_role, area_id int, area_name text)
language sql
stable
security definer
set search_path = public
as $$
  select s.user_id, s.display_name, s.role, s.area_id, a.name
  from public.staff s left join public.areas a on a.id = s.area_id
  where s.user_id = auth.uid() and s.active;
$$;

-- Personal activo de un área, para asignar un reclamo a un agente.
create or replace function public.area_staff(p_area_id int)
returns table (user_id uuid, display_name text, role public.staff_role)
language sql
stable
security definer
set search_path = public
as $$
  select s.user_id, s.display_name, s.role
  from public.staff s
  where s.area_id = p_area_id and s.active and s.role in ('AGENTE', 'SUPERVISOR')
    and public.staff_can_access(p_area_id)
  order by s.display_name;
$$;

-- ---------------------------------------------------------------------------
-- Vistas para el personal (filtran por área de forma explícita: corren como su dueño)
-- ---------------------------------------------------------------------------

-- Bandeja: incluye el contacto del vecino (solo el personal lo ve), la ubicación y los vecinos sumados.
create view public.staff_claims as
  select c.id, c.code, c.type_id, t.name as type_name, c.area_id, a.name as area_name, c.status,
         c.severity, c.reported_severity, c.severity_confirmed, c.description, c.address, c.reference, c.contact,
         extensions.st_y(c.location::extensions.geometry) as latitude,
         extensions.st_x(c.location::extensions.geometry) as longitude,
         c.assignee_id, s.display_name as assignee_name,
         c.created_at, c.first_response_due_at, c.first_response_at, c.due_at, c.mitigation_due_at, c.mitigated_at,
         c.paused_at, c.resolved_at, c.rating,
         (select count(*)::int from public.claim_followers f where f.claim_id = c.id) as followers,
         -- Si alguien que se sumó marcó una severidad mayor, la bandeja lo señala para revisar.
         (select max(f.reported_severity) from public.claim_followers f where f.claim_id = c.id) as followers_max_severity
  from public.claims c
  join public.claim_types t on t.id = c.type_id
  left join public.areas a on a.id = c.area_id
  left join public.staff s on s.user_id = c.assignee_id
  where public.staff_can_access(c.area_id);

-- Historial completo (con notas internas y quién actuó).
create view public.staff_claim_events as
  select e.id, e.claim_id, e.kind, e.from_status, e.to_status, e.from_severity, e.to_severity,
         a.name as area_name, s.display_name as actor_name, e.public_note, e.internal_note, e.created_at
  from public.claim_events e
  join public.claims c on c.id = e.claim_id
  left join public.areas a on a.id = e.area_id
  left join public.staff s on s.user_id = e.actor_id
  where public.staff_can_access(c.area_id);

revoke all on public.staff_claims, public.staff_claim_events from anon;
grant select on public.staff_claims, public.staff_claim_events to authenticated;

-- ---------------------------------------------------------------------------
-- Acciones
-- ---------------------------------------------------------------------------

-- Foto subida por el personal a su carpeta del bucket, asociada al reclamo.
create or replace function public.attach_staff_photo(p_claim_id uuid, p_path text, p_kind text)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  if p_path not like auth.uid()::text || '/' || p_claim_id::text || '/%' then
    raise exception 'PHOTO_NOT_UPLOADED';
  end if;
  if not exists (select 1 from storage.objects o where o.bucket_id = 'claim-photos' and o.name = p_path) then
    raise exception 'PHOTO_NOT_UPLOADED';
  end if;
  insert into public.claim_photos (claim_id, path, kind) values (p_claim_id, p_path, p_kind)
  on conflict (path) do nothing;
end;
$$;

-- Supervisor del área, mesa de entradas o admin asignan el reclamo a alguien del área.
create or replace function public.assign_claim(p_claim_id uuid, p_assignee uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  s public.staff := public.current_staff();
  c public.claims;
  v_name text;
begin
  if s.user_id is null or s.role = 'AGENTE' then
    raise exception 'FORBIDDEN';
  end if;
  select * into c from public.claims where id = p_claim_id for update;
  if not found then
    raise exception 'NOT_FOUND';
  end if;
  if not public.staff_can_access(c.area_id) then
    raise exception 'FORBIDDEN';
  end if;
  select display_name into v_name from public.staff
  where user_id = p_assignee and active and area_id = c.area_id and role in ('AGENTE', 'SUPERVISOR');
  if not found then
    raise exception 'INVALID_ASSIGNEE';
  end if;
  update public.claims set assignee_id = p_assignee, updated_at = now() where id = p_claim_id;
  -- Nota interna: el vecino no necesita saber qué agente lo tiene.
  insert into public.claim_events (claim_id, kind, area_id, actor_id, internal_note)
  values (p_claim_id, 'NOTE', c.area_id, auth.uid(), 'Asignado a ' || v_name);
end;
$$;

-- Nota pública (el vecino la ve y recibe push), interna, o ambas.
create or replace function public.add_claim_note(p_claim_id uuid, p_public_note text default null, p_internal_note text default null)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  c public.claims;
begin
  if (public.current_staff()).user_id is null then
    raise exception 'FORBIDDEN';
  end if;
  select * into c from public.claims where id = p_claim_id;
  if not found then
    raise exception 'NOT_FOUND';
  end if;
  if not public.staff_can_access(c.area_id) then
    raise exception 'FORBIDDEN';
  end if;
  if btrim(coalesce(p_public_note, '')) = '' and btrim(coalesce(p_internal_note, '')) = '' then
    raise exception 'REASON_REQUIRED';
  end if;
  insert into public.claim_events (claim_id, kind, area_id, actor_id, public_note, internal_note)
  values (p_claim_id, 'NOTE', c.area_id, auth.uid(), nullif(btrim(p_public_note), ''), nullif(btrim(p_internal_note), ''));
  if nullif(btrim(p_public_note), '') is not null then
    update public.claims set first_response_at = coalesce(first_response_at, now()), updated_at = now() where id = p_claim_id;
  end if;
end;
$$;

-- “Zona asegurada”: vallado, cinta, cono o corte de energía, con foto. Detiene la alarma de la medida
-- inmediata; el reclamo sigue abierto hasta la reparación.
create or replace function public.mark_mitigated(p_claim_id uuid, p_photo_path text, p_note text default null)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  c public.claims;
begin
  if (public.current_staff()).user_id is null then
    raise exception 'FORBIDDEN';
  end if;
  select * into c from public.claims where id = p_claim_id for update;
  if not found then
    raise exception 'NOT_FOUND';
  end if;
  if not public.staff_can_access(c.area_id) then
    raise exception 'FORBIDDEN';
  end if;
  if c.status in ('RESUELTO', 'RECHAZADO') then
    raise exception 'INVALID_TRANSITION';
  end if;
  if c.mitigated_at is not null then
    raise exception 'ALREADY_MITIGATED';
  end if;
  if btrim(coalesce(p_photo_path, '')) = '' then
    raise exception 'PHOTO_REQUIRED';
  end if;
  perform public.attach_staff_photo(p_claim_id, p_photo_path, 'MITIGACION');
  update public.claims set
    mitigated_at = now(),
    first_response_at = coalesce(first_response_at, now()),
    updated_at = now()
  where id = p_claim_id;
  insert into public.claim_events (claim_id, kind, area_id, actor_id, public_note)
  values (p_claim_id, 'MITIGATED', c.area_id, auth.uid(), nullif(btrim(p_note), ''));
end;
$$;

-- Resolver con nota (obligatoria, el vecino la ve) y foto de cierre opcional para el antes y después.
create or replace function public.resolve_claim(p_claim_id uuid, p_note text, p_photo_path text default null)
returns public.claim_status
language plpgsql
security definer
set search_path = public
as $$
begin
  if btrim(coalesce(p_note, '')) = '' then
    raise exception 'REASON_REQUIRED';
  end if;
  if nullif(btrim(p_photo_path), '') is not null then
    perform public.attach_staff_photo(p_claim_id, p_photo_path, 'CIERRE');
  end if;
  return public.change_claim_status(p_claim_id, 'RESUELTO', p_note);
end;
$$;

-- ---------------------------------------------------------------------------
-- Alertas de plazos (pg_cron horario)
-- ---------------------------------------------------------------------------

-- Cada alerta se registra una vez por vencimiento: si el plazo se recalcula (derivación, ajuste de
-- severidad) y vuelve a vencer, hay alerta nueva. La Fase 7 envía el push desde un webhook.
create table public.staff_alerts (
  id         bigint generated always as identity primary key,
  claim_id   uuid not null references public.claims on delete cascade,
  kind       text not null check (kind in ('OVERDUE', 'ESCALATED', 'HIGH_UNANSWERED')),
  area_id    int references public.areas,
  due_at     timestamptz not null,
  created_at timestamptz not null default now(),
  unique (claim_id, kind, due_at)
);
create index on public.staff_alerts (area_id, created_at desc);

alter table public.staff_alerts enable row level security;
create policy "alertas del área" on public.staff_alerts for select to authenticated
  using (public.staff_can_access(area_id));
revoke all on public.staff_alerts from anon;
grant select on public.staff_alerts to authenticated;

-- OVERDUE: venció la resolución (aviso al supervisor del área).
-- ESCALATED: lleva 48 h vencido (aviso a la Secretaría de Gobierno: rol ADMIN).
-- HIGH_UNANSWERED: severidad alta sin primera respuesta en 2 h.
-- En espera no vence: el reloj está detenido.
create or replace function public.escalate_claims(p_now timestamptz default now())
returns int
language plpgsql
security definer
set search_path = public
as $$
declare
  v_count int := 0;
  v_rows int;
begin
  insert into public.staff_alerts (claim_id, kind, area_id, due_at)
  select c.id, 'OVERDUE', c.area_id, c.due_at from public.claims c
  where c.status not in ('RESUELTO', 'RECHAZADO', 'EN_ESPERA') and c.due_at < p_now
  on conflict do nothing;
  get diagnostics v_rows = row_count;
  v_count := v_count + v_rows;

  insert into public.staff_alerts (claim_id, kind, area_id, due_at)
  select c.id, 'ESCALATED', c.area_id, c.due_at from public.claims c
  where c.status not in ('RESUELTO', 'RECHAZADO', 'EN_ESPERA') and c.due_at < p_now - interval '48 hours'
  on conflict do nothing;
  get diagnostics v_rows = row_count;
  v_count := v_count + v_rows;

  insert into public.staff_alerts (claim_id, kind, area_id, due_at)
  select c.id, 'HIGH_UNANSWERED', c.area_id, c.first_response_due_at from public.claims c
  where c.severity = 'ALTA' and c.first_response_at is null and c.first_response_due_at < p_now
    and c.status not in ('RESUELTO', 'RECHAZADO')
  on conflict do nothing;
  get diagnostics v_rows = row_count;
  return v_count + v_rows;
end;
$$;

revoke execute on function public.escalate_claims(timestamptz) from public, anon, authenticated;

-- En Supabase pg_cron va en pg_catalog (así lo indica su documentación).
create extension if not exists pg_cron with schema pg_catalog;
select cron.schedule('escalate-claims', '0 * * * *', 'select public.escalate_claims()');

-- ---------------------------------------------------------------------------
-- Tablero
-- ---------------------------------------------------------------------------

-- Métricas por área. Los abiertos y vencidos son el estado actual; los tiempos y porcentajes se
-- calculan sobre los reclamos creados en [p_from, p_to). Cada rol ve solo las áreas que trabaja.
create or replace function public.area_performance(p_from timestamptz, p_to timestamptz)
returns table (
  area_id int,
  area_name text,
  open_count int,
  overdue_count int,
  high_open_count int,
  created_count int,
  resolved_count int,
  avg_first_response_hours numeric,
  avg_resolution_days numeric,
  within_deadline_pct numeric,
  mitigated_on_time_pct numeric,
  high_reclassified_pct numeric,
  avg_rating numeric
)
language sql
stable
security definer
set search_path = public
as $$
  with visible as (
    select a.id, a.name from public.areas a where a.active and public.staff_can_access(a.id)
  ),
  period as (
    select c.* from public.claims c where c.created_at >= p_from and c.created_at < p_to
  )
  select
    v.id,
    v.name,
    (select count(*)::int from public.claims c where c.area_id = v.id and c.status not in ('RESUELTO', 'RECHAZADO')),
    (select count(*)::int from public.claims c where c.area_id = v.id
       and c.status not in ('RESUELTO', 'RECHAZADO', 'EN_ESPERA') and c.due_at < now()),
    (select count(*)::int from public.claims c where c.area_id = v.id
       and c.status not in ('RESUELTO', 'RECHAZADO') and c.severity = 'ALTA'),
    (select count(*)::int from period p where p.area_id = v.id),
    (select count(*)::int from period p where p.area_id = v.id and p.status = 'RESUELTO'),
    (select round(avg(extract(epoch from p.first_response_at - p.created_at) / 3600)::numeric, 1)
       from period p where p.area_id = v.id and p.first_response_at is not null),
    (select round(avg(extract(epoch from p.resolved_at - p.created_at) / 86400)::numeric, 1)
       from period p where p.area_id = v.id and p.status = 'RESUELTO'),
    (select round(100.0 * count(*) filter (where p.due_at is null or p.resolved_at <= p.due_at) / nullif(count(*), 0), 0)
       from period p where p.area_id = v.id and p.status = 'RESUELTO'),
    (select round(100.0 * count(*) filter (where p.mitigated_at <= p.mitigation_due_at) / nullif(count(*), 0), 0)
       from period p where p.area_id = v.id and p.mitigation_due_at is not null),
    (select round(100.0 * count(*) filter (where p.severity <> 'ALTA') / nullif(count(*), 0), 0)
       from period p where p.area_id = v.id and p.reported_severity = 'ALTA' and p.severity_confirmed),
    (select round(avg(p.rating)::numeric, 1) from period p where p.area_id = v.id and p.rating is not null)
  from visible v
  order by v.name;
$$;

-- Vista de métricas del mes en curso (la pide el plan; el tablero usa la función con el período elegido).
create view public.v_area_performance as
  select * from public.area_performance(
    date_trunc('month', now() at time zone 'America/Argentina/Cordoba') at time zone 'America/Argentina/Cordoba',
    now() + interval '1 second'
  );

revoke all on public.v_area_performance from anon;
grant select on public.v_area_performance to authenticated;

-- ---------------------------------------------------------------------------
-- Permisos de las funciones nuevas
-- ---------------------------------------------------------------------------

revoke execute on function public.my_staff_profile() from public, anon;
revoke execute on function public.area_staff(int) from public, anon;
revoke execute on function public.attach_staff_photo(uuid, text, text) from public, anon, authenticated;
revoke execute on function public.assign_claim(uuid, uuid) from public, anon;
revoke execute on function public.add_claim_note(uuid, text, text) from public, anon;
revoke execute on function public.mark_mitigated(uuid, text, text) from public, anon;
revoke execute on function public.resolve_claim(uuid, text, text) from public, anon;
revoke execute on function public.area_performance(timestamptz, timestamptz) from public, anon;

grant execute on function public.my_staff_profile() to authenticated;
grant execute on function public.area_staff(int) to authenticated;
grant execute on function public.assign_claim(uuid, uuid) to authenticated;
grant execute on function public.add_claim_note(uuid, text, text) to authenticated;
grant execute on function public.mark_mitigated(uuid, text, text) to authenticated;
grant execute on function public.resolve_claim(uuid, text, text) to authenticated;
grant execute on function public.area_performance(timestamptz, timestamptz) to authenticated;
