-- Fase 7: registro de dispositivos, calificación del vecino y destinatarios de los avisos push.
-- La Edge Function `notify-claim` no decide nada: pide a estas funciones a quién avisar y qué datos
-- mandar, y la app arma el texto.

-- Registrar el token de FCM del teléfono. Un token pertenece a un solo usuario: si el teléfono cambia
-- de cuenta (o el vecino anónimo se vincula a un e-mail), pasa al usuario nuevo.
create or replace function public.register_device_token(p_token text, p_app text)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is null then
    raise exception 'NOT_AUTHENTICATED';
  end if;
  if btrim(coalesce(p_token, '')) = '' or char_length(p_token) > 4096 then
    raise exception 'INVALID_TOKEN';
  end if;
  if p_app not in ('VECINO', 'GESTION') then
    raise exception 'INVALID_APP';
  end if;
  insert into public.device_tokens (token, user_id, app, updated_at)
  values (p_token, auth.uid(), p_app, now())
  on conflict (token) do update set user_id = excluded.user_id, app = excluded.app, updated_at = now();
end;
$$;

-- Al cerrar sesión en Gestión el teléfono deja de recibir avisos del personal.
create or replace function public.unregister_device_token(p_token text)
returns void
language sql
security definer
set search_path = public
as $$
  delete from public.device_tokens where token = p_token and user_id = auth.uid();
$$;

revoke execute on function public.register_device_token(text, text) from public, anon;
revoke execute on function public.unregister_device_token(text) from public, anon;
grant execute on function public.register_device_token(text, text) to authenticated;
grant execute on function public.unregister_device_token(text) to authenticated;

-- Calificación (boceto 10): de 1 a 5 con comentario opcional. Solo quien hizo el reclamo, solo si está
-- resuelto. Puede cambiarla mientras siga resuelto; si lo reabre, se borra y califica al cierre siguiente.
alter table public.claims
  add column rating_comment text check (char_length(rating_comment) <= 500);

create or replace function public.rate_claim(p_claim_id uuid, p_rating int, p_comment text default null)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  c public.claims;
begin
  if auth.uid() is null then
    raise exception 'NOT_AUTHENTICATED';
  end if;
  if p_rating is null or p_rating not between 1 and 5 then
    raise exception 'INVALID_RATING';
  end if;
  select * into c from public.claims where id = p_claim_id for update;
  if not found or c.citizen_id <> auth.uid() then
    raise exception 'NOT_FOUND';
  end if;
  if c.status <> 'RESUELTO' then
    raise exception 'NOT_RESOLVED';
  end if;
  if char_length(p_comment) > 500 then
    raise exception 'COMMENT_TOO_LONG';
  end if;
  update public.claims
  set rating = p_rating, rating_comment = nullif(btrim(p_comment), ''), updated_at = now()
  where id = p_claim_id;
end;
$$;

revoke execute on function public.rate_claim(uuid, int, text) from public, anon;
grant execute on function public.rate_claim(uuid, int, text) to authenticated;

create or replace function public.claims_clear_rating_on_reopen()
returns trigger
language plpgsql
as $$
begin
  if new.status = 'REABIERTO' and old.status = 'RESUELTO' then
    new.rating := null;
    new.rating_comment := null;
  end if;
  return new;
end;
$$;

create trigger claims_clear_rating_on_reopen
  before update of status on public.claims
  for each row execute function public.claims_clear_rating_on_reopen();

-- El vecino ve su calificación y cuándo se resolvió (para el plazo de 7 días para reabrir).
create or replace view public.citizen_claims as
  select c.id, c.code, c.type_id, t.name as type_name, a.name as area_name, c.status, c.severity,
         c.reported_severity, c.description, c.address, c.reference, c.created_at, c.due_at, c.resolved_at,
         c.citizen_id = auth.uid() as is_mine,
         case when c.citizen_id = auth.uid() then c.rating end as rating,
         case when c.citizen_id = auth.uid() then c.rating_comment end as rating_comment
  from public.claims c
  join public.claim_types t on t.id = c.type_id
  left join public.areas a on a.id = c.area_id
  where c.citizen_id = auth.uid() or public.is_claim_follower(c.id);

-- Gestión ve la calificación del vecino con su comentario (columna nueva al final de la vista).
create or replace view public.staff_claims as
  select c.id, c.code, c.type_id, t.name as type_name, c.area_id, a.name as area_name, c.status,
         c.severity, c.reported_severity, c.severity_confirmed, c.description, c.address, c.reference, c.contact,
         extensions.st_y(c.location::extensions.geometry) as latitude,
         extensions.st_x(c.location::extensions.geometry) as longitude,
         c.assignee_id, s.display_name as assignee_name,
         c.created_at, c.first_response_due_at, c.first_response_at, c.due_at, c.mitigation_due_at, c.mitigated_at,
         c.paused_at, c.resolved_at, c.rating,
         (select count(*)::int from public.claim_followers f where f.claim_id = c.id) as followers,
         (select max(f.reported_severity) from public.claim_followers f where f.claim_id = c.id) as followers_max_severity,
         c.rating_comment
  from public.claims c
  join public.claim_types t on t.id = c.type_id
  left join public.areas a on a.id = c.area_id
  left join public.staff s on s.user_id = c.assignee_id
  where public.staff_can_access(c.area_id);

-- Destinatarios de un evento del reclamo.
--  * Vecinos (autor y seguidores), app VECINO: todo lo que ven en su historial, menos lo que hicieron
--    ellos mismos y las notas solo internas.
--  * Personal, app GESTION: el alta de un reclamo, a quienes atienden el área (mesa de entradas si
--    queda en triage) y, si es alto, también a los supervisores. Quien actuó no recibe su propio aviso.
-- Canal: URGENTES si el reclamo es de severidad alta; si no, MIS_RECLAMOS o GESTION según la app.
create or replace function public.push_targets_for_event(p_event_id bigint)
returns table (token text, app text, channel text, claim_id uuid, code text, type_name text,
               event_kind text, status public.claim_status, severity public.claim_severity)
language sql
stable
security definer
set search_path = public
as $$
  with e as (
    select ev.*, c.code, c.citizen_id, c.severity as claim_severity, c.status as claim_status, c.type_id,
           c.area_id as claim_area_id, t.name as type_name, t.needs_triage
    from public.claim_events ev
    join public.claims c on c.id = ev.claim_id
    join public.claim_types t on t.id = c.type_id
    where ev.id = p_event_id
  ),
  citizens as (
    select e.citizen_id as user_id from e
    union
    select f.user_id from public.claim_followers f join e on f.claim_id = e.claim_id
  ),
  vecino as (
    select d.token, d.app from e
    join citizens u on true
    join public.device_tokens d on d.user_id = u.user_id and d.app = 'VECINO'
    where u.user_id is distinct from e.actor_id
      and not (e.kind = 'NOTE' and e.public_note is null)
  ),
  gestion as (
    select d.token, d.app from e
    join public.staff s on s.active
      and (
        (not e.needs_triage and s.area_id = e.claim_area_id and s.role in ('AGENTE', 'SUPERVISOR'))
        or (e.needs_triage and s.role = 'MESA_ENTRADAS')
      )
    join public.device_tokens d on d.user_id = s.user_id and d.app = 'GESTION'
    where e.kind = 'STATUS' and e.from_status is null
      and s.user_id is distinct from e.actor_id
  )
  select t.token, t.app,
         case when e.claim_severity = 'ALTA' then 'URGENTES'
              when t.app = 'VECINO' then 'MIS_RECLAMOS' else 'GESTION' end,
         e.claim_id, e.code, e.type_name, e.kind, coalesce(e.to_status, e.claim_status), e.claim_severity
  from (select * from vecino union select * from gestion) t
  cross join e;
$$;

-- Destinatarios de una alerta de plazos (Fase 6):
--  * OVERDUE: supervisores del área.
--  * ESCALATED: la Secretaría de Gobierno (admin).
--  * HIGH_UNANSWERED: agentes y supervisores del área (mesa de entradas si es de triage), por URGENTES.
create or replace function public.push_targets_for_alert(p_alert_id bigint)
returns table (token text, app text, channel text, claim_id uuid, code text, type_name text,
               alert_kind text, severity public.claim_severity)
language sql
stable
security definer
set search_path = public
as $$
  select d.token, d.app,
         case when a.kind = 'HIGH_UNANSWERED' then 'URGENTES' else 'GESTION' end,
         c.id, c.code, t.name, a.kind, c.severity
  from public.staff_alerts a
  join public.claims c on c.id = a.claim_id
  join public.claim_types t on t.id = c.type_id
  join public.staff s on s.active and case a.kind
      when 'OVERDUE' then s.role = 'SUPERVISOR' and s.area_id = a.area_id
      when 'ESCALATED' then s.role = 'ADMIN'
      else (s.role in ('AGENTE', 'SUPERVISOR') and s.area_id = a.area_id)
           or (t.needs_triage and s.role = 'MESA_ENTRADAS')
    end
  join public.device_tokens d on d.user_id = s.user_id and d.app = 'GESTION'
  where a.id = p_alert_id;
$$;

-- Solo la Edge Function (service_role) las usa.
revoke execute on function public.push_targets_for_event(bigint) from public, anon, authenticated;
revoke execute on function public.push_targets_for_alert(bigint) from public, anon, authenticated;
grant execute on function public.push_targets_for_event(bigint) to service_role;
grant execute on function public.push_targets_for_alert(bigint) to service_role;
