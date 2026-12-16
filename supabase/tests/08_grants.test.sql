begin;
select plan(12);

-- Sin estos permisos, RLS no alcanza: la app recibe "permission denied" (proyectos sin grants por defecto).
select ok(has_table_privilege('anon', 'public.claim_types', 'SELECT'), 'anon lee los tipos de reclamo');
select ok(has_table_privilege('anon', 'public.areas', 'SELECT'), 'anon lee las áreas');
select ok(has_table_privilege('authenticated', 'public.claim_types', 'SELECT'), 'con sesión lee los tipos');
select ok(has_table_privilege('authenticated', 'public.severity_rules', 'SELECT'), 'con sesión lee las reglas');
select ok(has_table_privilege('authenticated', 'public.holidays', 'SELECT'), 'con sesión lee los feriados');
select ok(has_table_privilege('authenticated', 'public.claim_photos', 'SELECT'), 'con sesión lee fotos (RLS)');
select ok(has_table_privilege('authenticated', 'public.claim_events', 'SELECT'), 'con sesión lee eventos (RLS)');
select ok(has_table_privilege('authenticated', 'public.staff', 'SELECT'), 'con sesión lee su ficha (RLS)');
select ok(has_table_privilege('service_role', 'public.device_tokens', 'DELETE'), 'notify-claim borra tokens');

-- Lo que debe seguir cerrado.
select ok(not has_table_privilege('anon', 'public.claims', 'SELECT'), 'anon no lee reclamos');
select ok(not has_column_privilege('authenticated', 'public.claims', 'citizen_id', 'SELECT'), 'nadie lee quién reclamó');
select ok(not has_table_privilege('anon', 'public.staff', 'SELECT'), 'anon no lee el personal');

select * from finish();
rollback;
