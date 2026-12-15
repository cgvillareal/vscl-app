begin;
\ir 00_helpers.psql
select plan(15);

select tests.new_user('autora@example.org') as autora, tests.new_user('vecino@example.org') as vecino,
       tests.new_user('agente@example.org') as agente, tests.new_user('otra-area@example.org') as otra \gset
insert into public.staff (user_id, area_id, role) values (:'agente', 3, 'AGENTE'), (:'otra', 2, 'AGENTE');
select gen_random_uuid() as bache \gset

select tests.login(:'autora');
select public.submit_claim(:'bache', 3, 'MEDIA', 'Calle intransitable después de la lluvia', -31.3700, -64.5170);
select tests.logout();
insert into public.claim_events (claim_id, kind, internal_note, public_note)
values (:'bache', 'NOTE', 'El vecino es pariente del concejal', null),
       (:'bache', 'NOTE', null, '¿Podés indicar la altura?');

select tests.login(:'vecino');
select is((select count(*)::int from public.claims), 0, 'un vecino no ve reclamos ajenos');
select results_eq(
  $$select is_mine, is_following from public.find_nearby_open_claim(3, -31.3702, -64.5171)$$,
  $$values (false, false)$$,
  'pero se entera de que hay uno igual a menos de 50 m'
);
select is((select count(*)::int from public.find_nearby_open_claim(3, -31.3800, -64.5170)), 0, 'a 1 km no es duplicado');
select is((select count(*)::int from public.find_nearby_open_claim(2, -31.3702, -64.5171)), 0, 'otro tipo no es duplicado');
select is(public.join_claim(:'bache', 'ALTA'), 1, 'se suma al reclamo');
select is((select count(*)::int from public.claims), 1, 'y desde entonces lo ve');
select throws_ok('select contact from public.claims', '42501', null, 'pero no el contacto de la autora');
select is((select is_mine from public.citizen_claims where id = :'bache'), false, 'figura como seguido');
select is(
  (select count(*)::int from public.claim_timeline where claim_id = :'bache'), 2,
  've el alta y la nota pública, no la interna'
);
select is((select count(*)::int from public.claim_events), 0, 'no lee los eventos con notas internas');

select tests.login(:'autora');
select throws_ok(format($$select public.join_claim(%L)$$, :'bache'), 'P0001', 'OWN_CLAIM', 'no se suma a lo propio');
select throws_ok(
  format($$update public.claims set description = 'Cambiado por la vecina' where id = %L$$, :'bache'),
  '42501', null, 'nadie actualiza reclamos directamente'
);
select is((select is_mine from public.citizen_claims where id = :'bache'), true, 'la vista marca lo propio');

select tests.login(:'agente');
select is((select count(*)::int from public.claim_events where claim_id = :'bache'), 3, 'el área ve todo el historial');
select tests.login(:'otra');
select is((select count(*)::int from public.claims), 0, 'otra área no lo ve');

select * from finish();
rollback;
