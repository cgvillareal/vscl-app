begin;
\ir 00_helpers.psql
select plan(13);

select tests.new_user('vecina@example.org') as vecina, tests.new_user('vecino@example.org') as vecino,
       tests.new_user('agente@example.org') as agente \gset
insert into public.staff (user_id, area_id, role, display_name) values (:'agente', 3, 'AGENTE', 'Ana');
select gen_random_uuid() as bache, gen_random_uuid() as luz \gset

select tests.login(:'vecina');
select public.register_device_token('t-vecina', 'VECINO');
select public.submit_claim(:'bache', 2, 'MEDIA', 'Bache grande frente a la plaza', -31.37, -64.517,
  null, 'Frente a la plaza', '351 555-1234', '{}');
select tests.login(:'vecino');
select public.submit_claim(:'luz', 1, 'BAJA', 'Luminaria apagada en la esquina', -31.371, -64.518,
  null, null, 'vecino@example.org', '{}');
select tests.login(:'vecina');
select public.join_claim(:'luz', 'MEDIA');

-- Solo cuentas de vecinos, con sesión.
select tests.logout();
select throws_ok($$select public.delete_my_data()$$, 'P0001', 'NOT_AUTHENTICATED', 'sin sesión no se puede');
select tests.login(:'agente');
select throws_ok($$select public.delete_my_data()$$, 'P0001', 'STAFF_ACCOUNT', 'el personal no se borra desde la app');

select tests.login(:'vecina');
select lives_ok($$select public.delete_my_data()$$, 'la vecina borra sus datos');
select tests.logout(); -- lo que sigue se revisa con permisos de administrador

select is((select count(*)::int from auth.users where id = :'vecina'), 0, 'la cuenta ya no existe');
select is((select count(*)::int from public.device_tokens where user_id = :'vecina'), 0, 'sin tokens de avisos');
select is((select count(*)::int from public.claim_followers where user_id = :'vecina'), 0, 'ya no sigue reclamos');
select is((select count(*)::int from public.claims where citizen_id = :'vecina'), 0, 'ningún reclamo la nombra');
select is((select count(*)::int from public.claim_events where actor_id = :'vecina'), 0, 'ni el historial');

-- El reclamo sigue, sin contacto, para el área.
select is((select contact from public.claims where id = :'bache'), null, 'sin el teléfono');
select is((select description from public.claims where id = :'bache'), 'Bache grande frente a la plaza',
  'el reclamo queda como registro municipal');
select isnt((select citizen_id from public.claims where id = :'bache'), null, 'citizen_id sigue siendo not null');

-- El otro vecino no pierde nada, y no puede tomar el reclamo huérfano.
select is((select contact from public.claims where id = :'luz'), 'vecino@example.org', 'los datos de otros quedan');
select tests.login(:'vecino');
select throws_ok(format($$select public.submit_claim(%L, 2, 'MEDIA', 'Bache grande frente a la plaza', -31.37,
  -64.517, null, null, null, '{}')$$, :'bache'), 'P0001', 'CONFLICT', 'nadie se apropia del reclamo anonimizado');

select * from finish();
rollback;
