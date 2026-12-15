-- Lógica de reclamos: plazos, alta, duplicados, transiciones y severidad.
-- Todas las funciones que escriben son SECURITY DEFINER con search_path fijo: el cliente nunca
-- actualiza tablas directamente (RLS no da permisos de escritura sobre claims).

-- ---------------------------------------------------------------------------
-- Plazos
-- ---------------------------------------------------------------------------

-- Suma días hábiles (lunes a viernes, sin feriados) conservando la hora local de Córdoba.
create or replace function public.add_business_days(p_from timestamptz, p_days int)
returns timestamptz
language plpgsql
stable
set search_path = public
as $$
declare
  v_local timestamp := p_from at time zone 'America/Argentina/Cordoba';
  v_day date := v_local::date;
  v_count int := 0;
begin
  if p_days is null or p_days <= 0 then
    return p_from;
  end if;
  while v_count < p_days loop
    v_day := v_day + 1;
    if extract(isodow from v_day) < 6 and not exists (select 1 from public.holidays h where h.day = v_day) then
      v_count := v_count + 1;
    end if;
  end loop;
  return (v_day + v_local::time) at time zone 'America/Argentina/Cordoba';
end;
$$;

-- Vencimientos según el tipo y la severidad (tabla severity_rules).
create or replace function public.claim_due_dates(p_type_id int, p_severity public.claim_severity, p_from timestamptz)
returns table (first_response_due_at timestamptz, due_at timestamptz, mitigation_due_at timestamptz)
language plpgsql
stable
set search_path = public
as $$
declare
  t public.claim_types;
  r public.severity_rules;
begin
  select * into strict t from public.claim_types where id = p_type_id;
  select * into strict r from public.severity_rules where severity = p_severity;

  first_response_due_at := p_from + make_interval(
    hours => coalesce(r.first_response_hours_override, ceil(t.first_response_hours * r.first_response_factor)::int)
  );
  due_at := case
    when t.resolution_business_days is not null then
      public.add_business_days(p_from, ceil(t.resolution_business_days * r.resolution_factor)::int)
    when t.resolution_hours is not null then
      p_from + make_interval(hours => ceil(t.resolution_hours * r.resolution_factor)::int)
  end;
  mitigation_due_at := case when r.mitigation_hours is not null then p_from + make_interval(hours => r.mitigation_hours) end;
  return next;
end;
$$;

-- ---------------------------------------------------------------------------
-- Alta: el trigger completa lo que el vecino no decide
-- ---------------------------------------------------------------------------

create or replace function public.claims_before_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  t public.claim_types;
  v_year int := extract(year from now() at time zone 'America/Argentina/Cordoba');
  v_number int;
  d record;
begin
  select * into strict t from public.claim_types where id = new.type_id;

  insert into public.claim_code_counters as c (year, last) values (v_year, 1)
  on conflict (year) do update set last = c.last + 1
  returning last into v_number;

  new.code := format('R-%s-%s', v_year, lpad(v_number::text, 6, '0'));
  new.area_id := t.default_area_id;
  new.status := case when t.needs_triage then 'RECIBIDO' else 'ASIGNADO' end::public.claim_status;
  new.severity := new.reported_severity;
  new.severity_confirmed := false;
  new.created_at := now();
  new.updated_at := now();

  select * into d from public.claim_due_dates(new.type_id, new.severity, new.created_at);
  new.first_response_due_at := d.first_response_due_at;
  new.due_at := d.due_at;
  new.mitigation_due_at := d.mitigation_due_at;
  return new;
end;
$$;

create trigger claims_before_insert
before insert on public.claims
for each row execute function public.claims_before_insert();

-- Primer evento del historial (dispara el push “Recibimos tu reclamo…” en la Fase 7).
create or replace function public.claims_after_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.claim_events (claim_id, kind, to_status, to_severity, area_id, actor_id)
  values (new.id, 'STATUS', new.status, new.severity, new.area_id, new.citizen_id);
  return new;
end;
$$;

create trigger claims_after_insert
after insert on public.claims
for each row execute function public.claims_after_insert();

-- ---------------------------------------------------------------------------
-- Vecino: enviar, buscar duplicados y sumarse
-- ---------------------------------------------------------------------------

-- Errores con código estable (SQLSTATE P0001 + mensaje) que la app traduce a texto.
-- Idempotente por p_id: WorkManager puede reintentar después de un corte sin crear otro reclamo.
create or replace function public.submit_claim(
  p_id uuid,
  p_type_id int,
  p_severity public.claim_severity,
  p_description text,
  p_latitude double precision,
  p_longitude double precision,
  p_address text default null,
  p_reference text default null,
  p_contact text default null,
  p_photo_paths text[] default '{}'
)
returns table (id uuid, code text, status public.claim_status, area_name text, due_at timestamptz)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
  v_uid uuid := auth.uid();
  t public.claim_types;
  v_existing public.claims;
  v_photos text[] := coalesce(p_photo_paths, '{}');
  v_point extensions.geography := extensions.st_setsrid(extensions.st_makepoint(p_longitude, p_latitude), 4326)::extensions.geography;
  v_center extensions.geography := extensions.st_setsrid(extensions.st_makepoint(-64.5175231, -31.3702739), 4326)::extensions.geography;
  v_today date := (now() at time zone 'America/Argentina/Cordoba')::date;
begin
  if v_uid is null then
    raise exception 'NOT_AUTHENTICATED';
  end if;

  select * into v_existing from public.claims c where c.id = p_id;
  if found then
    if v_existing.citizen_id <> v_uid then
      raise exception 'CONFLICT';
    end if;
    return query
      select c.id, c.code, c.status, a.name, c.due_at
      from public.claims c left join public.areas a on a.id = c.area_id
      where c.id = p_id;
    return;
  end if;

  select * into t from public.claim_types ct where ct.id = p_type_id and ct.active;
  if not found then
    raise exception 'UNKNOWN_TYPE';
  end if;
  if p_severity is null or not (p_severity = any (t.allowed_severities)) then
    raise exception 'SEVERITY_NOT_ALLOWED';
  end if;
  if char_length(btrim(coalesce(p_description, ''))) not between 10 and 500 then
    raise exception 'DESCRIPTION_LENGTH';
  end if;
  if cardinality(v_photos) > 3 then
    raise exception 'TOO_MANY_PHOTOS';
  end if;
  if (t.photo_required or p_severity = 'ALTA') and cardinality(v_photos) = 0 then
    raise exception 'PHOTO_REQUIRED';
  end if;
  -- Las fotos se suben antes al bucket, en la carpeta {usuario}/{reclamo}/.
  if exists (select 1 from unnest(v_photos) p where p not like v_uid::text || '/' || p_id::text || '/%')
     or (select count(*) from storage.objects o where o.bucket_id = 'claim-photos' and o.name = any (v_photos))
        <> cardinality(v_photos) then
    raise exception 'PHOTO_NOT_UPLOADED';
  end if;
  -- Resguardo contra coordenadas absurdas; el aviso de “fuera del ejido” lo da la app antes.
  if not extensions.st_dwithin(v_point, v_center, 15000) then
    raise exception 'OUT_OF_AREA';
  end if;
  if (select count(*) from public.claims c
      where c.citizen_id = v_uid and (c.created_at at time zone 'America/Argentina/Cordoba')::date = v_today) >= 5 then
    raise exception 'DAILY_LIMIT';
  end if;

  insert into public.claims (id, citizen_id, type_id, description, location, address, reference, contact, reported_severity, severity)
  values (p_id, v_uid, p_type_id, btrim(p_description), v_point, p_address, nullif(btrim(p_reference), ''),
          nullif(btrim(p_contact), ''), p_severity, p_severity);

  insert into public.claim_photos (claim_id, path, kind)
  select p_id, p, 'VECINO' from unnest(v_photos) p;

  return query
    select c.id, c.code, c.status, a.name, c.due_at
    from public.claims c left join public.areas a on a.id = c.area_id
    where c.id = p_id;
end;
$$;

-- Reclamo abierto del mismo tipo a menos de p_radius_m metros (el más cercano).
-- SECURITY DEFINER porque el vecino no ve reclamos ajenos: devuelve solo lo necesario para ofrecer sumarse.
create or replace function public.find_nearby_open_claim(
  p_type_id int,
  p_latitude double precision,
  p_longitude double precision,
  p_radius_m double precision default 50
)
returns table (
  id uuid, code text, status public.claim_status, severity public.claim_severity,
  created_at timestamptz, followers int, distance_m double precision, is_mine boolean, is_following boolean
)
language sql
stable
security definer
set search_path = public, extensions
as $$
  with here as (
    select extensions.st_setsrid(extensions.st_makepoint(p_longitude, p_latitude), 4326)::extensions.geography as point
  )
  select c.id, c.code, c.status, c.severity, c.created_at,
         (select count(*)::int from public.claim_followers f where f.claim_id = c.id),
         extensions.st_distance(c.location, here.point),
         c.citizen_id = auth.uid(),
         exists (select 1 from public.claim_followers f where f.claim_id = c.id and f.user_id = auth.uid())
  from public.claims c, here
  where auth.uid() is not null
    and c.type_id = p_type_id
    and c.status not in ('RESUELTO', 'RECHAZADO')
    and extensions.st_dwithin(c.location, here.point, least(p_radius_m, 200))
  order by extensions.st_distance(c.location, here.point)
  limit 1;
$$;

-- El vecino se suma a un reclamo abierto: lo sigue y recibe sus avisos.
create or replace function public.join_claim(p_claim_id uuid, p_severity public.claim_severity default null)
returns int
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  c public.claims;
  v_followers int;
begin
  if v_uid is null then
    raise exception 'NOT_AUTHENTICATED';
  end if;
  select * into c from public.claims where id = p_claim_id;
  if not found or c.status in ('RESUELTO', 'RECHAZADO') then
    raise exception 'NOT_FOUND';
  end if;
  if c.citizen_id = v_uid then
    raise exception 'OWN_CLAIM';
  end if;
  insert into public.claim_followers (claim_id, user_id, reported_severity)
  values (p_claim_id, v_uid, p_severity)
  on conflict (claim_id, user_id) do update set reported_severity = excluded.reported_severity;
  select count(*) into v_followers from public.claim_followers where claim_id = p_claim_id;
  return v_followers;
end;
$$;

-- ---------------------------------------------------------------------------
-- Estados y severidad (los usa Gestión; el vecino solo puede reabrir)
-- ---------------------------------------------------------------------------

create or replace function public.claim_can_move(p_from public.claim_status, p_to public.claim_status)
returns boolean
language sql
immutable
as $$
  select case p_from
    when 'RECIBIDO' then p_to in ('ASIGNADO', 'RECHAZADO')
    when 'ASIGNADO' then p_to in ('EN_CURSO', 'DERIVADO', 'RECHAZADO')
    when 'DERIVADO' then p_to in ('ASIGNADO', 'RESUELTO')
    when 'EN_CURSO' then p_to in ('EN_ESPERA', 'RESUELTO')
    when 'EN_ESPERA' then p_to in ('EN_CURSO')
    when 'RESUELTO' then p_to in ('REABIERTO')
    when 'REABIERTO' then p_to in ('EN_CURSO')
    else false
  end;
$$;

-- Personal activo que llama, o null si es un vecino.
create or replace function public.current_staff()
returns public.staff
language sql
stable
security definer
set search_path = public
as $$
  select * from public.staff where user_id = auth.uid() and active;
$$;

-- ¿El personal puede ver y trabajar este reclamo? Admin y mesa de entradas, todos; el resto, su área.
create or replace function public.staff_can_access(p_area_id int)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.staff s
    where s.user_id = auth.uid() and s.active
      and (s.role in ('ADMIN', 'MESA_ENTRADAS') or s.area_id = p_area_id)
  );
$$;

create or replace function public.change_claim_status(
  p_claim_id uuid,
  p_to public.claim_status,
  p_public_note text default null,
  p_internal_note text default null,
  p_area_id int default null
)
returns public.claim_status
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  s public.staff := public.current_staff();
  c public.claims;
  v_area int;
  v_allowed public.claim_status[];
  d record;
begin
  if v_uid is null then
    raise exception 'NOT_AUTHENTICATED';
  end if;
  select * into c from public.claims where id = p_claim_id for update;
  if not found then
    raise exception 'NOT_FOUND';
  end if;
  if not public.claim_can_move(c.status, p_to) then
    raise exception 'INVALID_TRANSITION';
  end if;

  if s.user_id is null then
    -- Vecino: solo reabre lo suyo dentro de los 7 días.
    if c.citizen_id <> v_uid or p_to <> 'REABIERTO' then
      raise exception 'FORBIDDEN';
    end if;
    if c.resolved_at < now() - interval '7 days' then
      raise exception 'REOPEN_EXPIRED';
    end if;
  else
    if not public.staff_can_access(c.area_id) then
      raise exception 'FORBIDDEN';
    end if;
    v_allowed := case s.role
      when 'AGENTE' then '{EN_CURSO,EN_ESPERA,RESUELTO}'
      when 'SUPERVISOR' then '{ASIGNADO,EN_CURSO,EN_ESPERA,DERIVADO,RESUELTO,RECHAZADO}'
      when 'MESA_ENTRADAS' then '{ASIGNADO,DERIVADO,RECHAZADO}'
      when 'ADMIN' then '{ASIGNADO,EN_CURSO,EN_ESPERA,DERIVADO,RESUELTO,RECHAZADO,REABIERTO}'
    end::public.claim_status[];
    if not (p_to = any (v_allowed)) then
      raise exception 'FORBIDDEN';
    end if;
  end if;

  if p_to in ('RECHAZADO', 'DERIVADO', 'EN_ESPERA') and btrim(coalesce(p_public_note, '')) = '' then
    raise exception 'REASON_REQUIRED';
  end if;

  v_area := coalesce(p_area_id, c.area_id);
  if p_area_id is not null and not exists (select 1 from public.areas where id = p_area_id and active) then
    raise exception 'UNKNOWN_AREA';
  end if;

  -- Derivar o reasignar a otra área reinicia el plazo con el reloj de esa área.
  if p_to in ('DERIVADO', 'ASIGNADO') and v_area is distinct from c.area_id then
    select * into d from public.claim_due_dates(c.type_id, c.severity, now());
    c.due_at := d.due_at;
  end if;
  -- EN_ESPERA detiene el reloj; al retomar se corre el vencimiento lo que duró la pausa.
  if p_to = 'EN_ESPERA' then
    c.paused_at := now();
  elsif c.status = 'EN_ESPERA' and c.paused_at is not null then
    c.due_at := c.due_at + (now() - c.paused_at);
    c.paused_at := null;
  end if;

  update public.claims set
    status = p_to,
    area_id = v_area,
    due_at = c.due_at,
    paused_at = c.paused_at,
    first_response_at = case when s.user_id is not null then coalesce(first_response_at, now()) else first_response_at end,
    resolved_at = case when p_to = 'RESUELTO' then now() else resolved_at end,
    assignee_id = case when p_to = 'EN_CURSO' and s.role = 'AGENTE' then v_uid else assignee_id end,
    updated_at = now()
  where id = p_claim_id;

  insert into public.claim_events (claim_id, kind, from_status, to_status, area_id, actor_id, public_note, internal_note)
  values (p_claim_id, 'STATUS', c.status, p_to, v_area, v_uid, nullif(btrim(p_public_note), ''), nullif(btrim(p_internal_note), ''));

  return p_to;
end;
$$;

-- Confirmar o ajustar la severidad: supervisor del área, mesa de entradas o admin.
-- Cambiarla exige un motivo que el vecino ve y recalcula los vencimientos desde el alta.
create or replace function public.set_claim_severity(p_claim_id uuid, p_severity public.claim_severity, p_reason text default null)
returns public.claim_severity
language plpgsql
security definer
set search_path = public
as $$
declare
  s public.staff := public.current_staff();
  c public.claims;
  t public.claim_types;
  d record;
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
  select * into t from public.claim_types where id = c.type_id;
  if not (p_severity = any (t.allowed_severities)) then
    raise exception 'SEVERITY_NOT_ALLOWED';
  end if;
  if p_severity <> c.severity and btrim(coalesce(p_reason, '')) = '' then
    raise exception 'REASON_REQUIRED';
  end if;

  select * into d from public.claim_due_dates(c.type_id, p_severity, c.created_at);
  update public.claims set
    severity = p_severity,
    severity_confirmed = true,
    first_response_due_at = d.first_response_due_at,
    due_at = case when c.paused_at is null then d.due_at else c.due_at end,
    mitigation_due_at = d.mitigation_due_at,
    updated_at = now()
  where id = p_claim_id;

  insert into public.claim_events (claim_id, kind, from_severity, to_severity, area_id, actor_id, public_note)
  values (p_claim_id, 'SEVERITY', c.severity, p_severity, c.area_id, auth.uid(), nullif(btrim(p_reason), ''));

  return p_severity;
end;
$$;
