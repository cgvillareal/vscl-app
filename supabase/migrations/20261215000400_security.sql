-- Seguridad: RLS, vista del historial para el vecino, permisos de funciones y bucket de fotos.

alter table public.areas enable row level security;
alter table public.claim_types enable row level security;
alter table public.severity_rules enable row level security;
alter table public.holidays enable row level security;
alter table public.staff enable row level security;
alter table public.claim_code_counters enable row level security;
alter table public.claims enable row level security;
alter table public.claim_photos enable row level security;
alter table public.claim_followers enable row level security;
alter table public.claim_events enable row level security;
alter table public.device_tokens enable row level security;

-- Configuración: lectura pública (la app la necesita para armar el formulario).
create policy "configuración visible" on public.areas for select using (true);
create policy "configuración visible" on public.claim_types for select using (true);
create policy "configuración visible" on public.severity_rules for select using (true);
create policy "configuración visible" on public.holidays for select using (true);

create policy "cada uno ve su ficha; admin, todas" on public.staff for select to authenticated
  using (user_id = auth.uid() or (public.current_staff()).role = 'ADMIN');

-- Reclamos: el vecino ve los suyos y los que sigue; el personal, los de su área; admin y mesa, todos.
-- No hay políticas de insert/update/delete: todo pasa por los RPC (SECURITY DEFINER).
-- Seguir un reclamo, sin pasar por la RLS de claim_followers (que consulta claims): evita la recursión.
create or replace function public.is_claim_follower(p_claim_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (select 1 from public.claim_followers f where f.claim_id = p_claim_id and f.user_id = auth.uid());
$$;

create policy "reclamos visibles" on public.claims for select to authenticated using (
  citizen_id = auth.uid()
  or public.is_claim_follower(claims.id)
  or public.staff_can_access(claims.area_id)
);

-- Fotos y seguidores: visibles si el reclamo lo es (la subconsulta aplica la RLS de claims).
create policy "fotos de reclamos visibles" on public.claim_photos for select to authenticated
  using (exists (select 1 from public.claims c where c.id = claim_id));

create policy "seguimientos propios o del área" on public.claim_followers for select to authenticated
  using (user_id = auth.uid() or exists (select 1 from public.claims c where c.id = claim_id and public.staff_can_access(c.area_id)));

-- Eventos completos (con notas internas): solo el personal.
create policy "historial completo para el personal" on public.claim_events for select to authenticated
  using (exists (select 1 from public.claims c where c.id = claim_id and public.staff_can_access(c.area_id)));

create policy "tokens propios" on public.device_tokens for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- Quien se suma a un reclamo no debe ver quién lo hizo ni su contacto (Ley 25.326): esas dos columnas
-- quedan fuera del permiso de lectura. Gestión obtiene el contacto con un RPC (Fase 6).
revoke all on public.claims from anon, authenticated;
grant select (
  id, code, type_id, area_id, assignee_id, description, location, address, reference, status,
  reported_severity, severity, severity_confirmed, first_response_due_at, due_at, mitigation_due_at,
  mitigated_at, first_response_at, paused_at, resolved_at, rating, created_at, updated_at
) on public.claims to authenticated;

-- Reclamos del vecino (propios y seguidos) listos para la app: nombres de tipo y área, y si es propio.
create view public.citizen_claims as
  select c.id, c.code, c.type_id, t.name as type_name, a.name as area_name, c.status, c.severity,
         c.reported_severity, c.description, c.address, c.reference, c.created_at, c.due_at, c.resolved_at,
         c.citizen_id = auth.uid() as is_mine
  from public.claims c
  join public.claim_types t on t.id = c.type_id
  left join public.areas a on a.id = c.area_id
  where c.citizen_id = auth.uid() or public.is_claim_follower(c.id);

revoke all on public.citizen_claims from anon;
grant select on public.citizen_claims to authenticated;

-- Historial para el vecino: sin notas internas ni quién actuó. La vista corre con los permisos de su
-- dueño, así que filtra explícitamente por autor o seguidor.
create view public.claim_timeline as
  select e.id, e.claim_id, e.kind, e.from_status, e.to_status, e.from_severity, e.to_severity,
         a.name as area_name, e.public_note, e.created_at
  from public.claim_events e
  join public.claims c on c.id = e.claim_id
  left join public.areas a on a.id = e.area_id
  where (e.kind <> 'NOTE' or e.public_note is not null)
    and (c.citizen_id = auth.uid()
         or exists (select 1 from public.claim_followers f where f.claim_id = c.id and f.user_id = auth.uid()));

revoke all on public.claim_timeline from anon;
grant select on public.claim_timeline to authenticated;

-- Funciones: solo usuarios con sesión (el vecino entra con login anónimo, que también es authenticated).
revoke execute on function public.submit_claim(uuid, int, public.claim_severity, text, double precision, double precision, text, text, text, text[]) from public, anon;
revoke execute on function public.find_nearby_open_claim(int, double precision, double precision, double precision) from public, anon;
revoke execute on function public.join_claim(uuid, public.claim_severity) from public, anon;
revoke execute on function public.change_claim_status(uuid, public.claim_status, text, text, int) from public, anon;
revoke execute on function public.set_claim_severity(uuid, public.claim_severity, text) from public, anon;
revoke execute on function public.claims_before_insert() from public, anon, authenticated;
revoke execute on function public.claims_after_insert() from public, anon, authenticated;

grant execute on function public.submit_claim(uuid, int, public.claim_severity, text, double precision, double precision, text, text, text, text[]) to authenticated;
grant execute on function public.find_nearby_open_claim(int, double precision, double precision, double precision) to authenticated;
grant execute on function public.join_claim(uuid, public.claim_severity) to authenticated;
grant execute on function public.change_claim_status(uuid, public.claim_status, text, text, int) to authenticated;
grant execute on function public.set_claim_severity(uuid, public.claim_severity, text) to authenticated;

-- Fotos: bucket privado, JPEG de hasta 5 MiB. Cada usuario sube solo a su carpeta ({usuario}/{reclamo}/…)
-- y lee lo suyo o las fotos de reclamos que puede ver (la app pide URLs firmadas de corta duración).
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('claim-photos', 'claim-photos', false, 5242880, '{image/jpeg}');

create policy "subir a la carpeta propia" on storage.objects for insert to authenticated
  with check (bucket_id = 'claim-photos' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "ver fotos propias o de reclamos visibles" on storage.objects for select to authenticated
  using (
    bucket_id = 'claim-photos'
    and ((storage.foldername(name))[1] = auth.uid()::text
         or exists (select 1 from public.claim_photos p where p.path = name))
  );
