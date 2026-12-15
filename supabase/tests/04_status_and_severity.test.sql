begin;
\ir 00_helpers.psql
select plan(14);

select tests.new_user('vecina@example.org') as vecina, tests.new_user('agente@example.org') as agente,
       tests.new_user('supervisor@example.org') as supervisor, tests.new_user('mesa@example.org') as mesa \gset
insert into public.staff (user_id, area_id, role) values
  (:'agente', 3, 'AGENTE'), (:'supervisor', 3, 'SUPERVISOR'), (:'mesa', null, 'MESA_ENTRADAS');
select gen_random_uuid() as bache \gset

select tests.login(:'vecina');
select public.submit_claim(:'bache', 3, 'ALTA', 'Socavón que corta la calle', -31.37, -64.517,
  p_photo_paths => array[(select tests.upload(:'vecina' || '/' || :'bache' || '/1.jpg'))]);
select throws_ok(format($$select public.change_claim_status(%L, 'EN_CURSO')$$, :'bache'), 'P0001', 'FORBIDDEN',
  'el vecino no cambia estados');

select tests.login(:'agente');
select throws_ok(format($$select public.change_claim_status(%L, 'RESUELTO')$$, :'bache'), 'P0001', 'INVALID_TRANSITION',
  'de asignado no se pasa a resuelto');
select throws_ok(format($$select public.change_claim_status(%L, 'RECHAZADO', 'No corresponde')$$, :'bache'), 'P0001', 'FORBIDDEN',
  'el agente no rechaza');
select is(public.change_claim_status(:'bache', 'EN_CURSO'), 'EN_CURSO'::public.claim_status, 'el agente lo toma');
select isnt((select first_response_at from public.claims where id = :'bache'), null, 'cuenta como primera respuesta');
select is((select assignee_id from public.claims where id = :'bache'), :'agente'::uuid, 'queda asignado a quien lo tomó');
select throws_ok(format($$select public.change_claim_status(%L, 'EN_ESPERA', '  ')$$, :'bache'), 'P0001', 'REASON_REQUIRED',
  'pausar exige motivo');
select is(public.change_claim_status(:'bache', 'EN_ESPERA', 'Faltan materiales'), 'EN_ESPERA'::public.claim_status, 'pausa con motivo');
select throws_ok(format($$select public.set_claim_severity(%L, 'MEDIA', 'No corta la calle')$$, :'bache'), 'P0001', 'FORBIDDEN',
  'el agente no ajusta la severidad');

select tests.login(:'supervisor');
select throws_ok(format($$select public.set_claim_severity(%L, 'MEDIA')$$, :'bache'), 'P0001', 'REASON_REQUIRED',
  'bajar la severidad exige motivo');
select is(public.set_claim_severity(:'bache', 'MEDIA', 'Se puede circular por un costado'), 'MEDIA'::public.claim_severity,
  'el supervisor la ajusta');
select is((select mitigation_due_at from public.claims where id = :'bache'), null, 'media no tiene medida inmediata');

select tests.login(:'vecina');
select is(
  (select array_agg(kind order by id) from public.claim_timeline where claim_id = :'bache'),
  array['STATUS', 'STATUS', 'STATUS', 'SEVERITY'],
  'la vecina ve cada paso, con el motivo'
);

select tests.login(:'mesa');
select is(
  (select count(*)::int from public.claims), 1, 'mesa de entradas ve reclamos de cualquier área'
);

select * from finish();
rollback;
