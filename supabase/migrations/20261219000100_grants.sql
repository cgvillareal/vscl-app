-- Permisos explícitos sobre las tablas que la app lee directo.
--
-- RLS solo filtra filas: además hace falta GRANT sobre la tabla. Los proyectos de Supabase creados
-- desde 2026 ya no otorgan permisos por defecto a anon y authenticated en el esquema public, y las
-- políticas de 20261215000400_security.sql quedaban sin efecto ("permission denied for table ...").
-- Se otorga exactamente lo que cada política prevé; las escrituras siguen pasando por los RPC.

-- Configuración del formulario: lectura pública (antes y después de la sesión anónima).
grant select on public.areas, public.claim_types, public.severity_rules, public.holidays to anon, authenticated;

-- Filas filtradas por RLS para quien tiene sesión.
grant select on public.staff, public.claim_photos, public.claim_followers, public.claim_events to authenticated;
grant select, insert, update, delete on public.device_tokens to authenticated;

-- notify-claim borra los tokens que FCM rechaza.
grant select, delete on public.device_tokens to service_role;
