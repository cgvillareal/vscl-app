-- Derecho de supresión (Ley 25.326, art. 16): el vecino borra sus datos desde la app.
--
-- Se borra la cuenta anónima (y en cascada sus tokens de avisos y los reclamos que seguía), y de sus
-- reclamos el contacto y el comentario de la calificación. El reclamo sigue como registro municipal
-- (lugar, tipo, descripción, fotos e historial) sin nada que lo vincule a la persona: citizen_id pasa
-- a un uuid al azar distinto por reclamo. Así la columna sigue siendo not null y las comparaciones
-- `citizen_id <> auth.uid()` de submit_claim, change_claim_status y rate_claim siguen siendo correctas.
--
-- Las fotos quedan en la carpeta {uuid de la cuenta borrada}/ del bucket: las agrupa entre sí, pero
-- ese uuid ya no corresponde a ninguna cuenta.

alter table public.claims drop constraint claims_citizen_id_fkey;

comment on column public.claims.citizen_id is
  'Cuenta del vecino que lo cargó. Si borra sus datos, un uuid al azar: el reclamo queda sin vínculo.';

create or replace function public.delete_my_data()
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
begin
  if v_uid is null then
    raise exception 'NOT_AUTHENTICATED';
  end if;
  -- El personal se da de baja desde la administración (docs/fase-6.md), no desde la app.
  if exists (select 1 from public.staff where user_id = v_uid) then
    raise exception 'STAFF_ACCOUNT';
  end if;

  update public.claims
  set citizen_id = gen_random_uuid(), contact = null, rating_comment = null, updated_at = now()
  where citizen_id = v_uid;

  update public.claim_events set actor_id = null where actor_id = v_uid;

  -- En cascada: claim_followers y device_tokens.
  delete from auth.users where id = v_uid;
end;
$$;

revoke all on function public.delete_my_data() from public, anon;
grant execute on function public.delete_my_data() to authenticated;
