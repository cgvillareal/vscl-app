begin;
\ir 00_helpers.psql
select plan(22);

select tests.new_user('vecina@example.org') as vecina, tests.new_user('agente@example.org') as agente,
       tests.new_user('supervisor@example.org') as supervisor, tests.new_user('admin@example.org') as admin,
       tests.new_user('otra@example.org') as otra \gset
insert into public.staff (user_id, area_id, role, display_name) values
  (:'agente', 3, 'AGENTE', 'Ana Agente'), (:'supervisor', 3, 'SUPERVISOR', 'Sergio Supervisor'),
  (:'admin', null, 'ADMIN', 'Secretaría'), (:'otra', 2, 'AGENTE', 'Otro Agente');
select gen_random_uuid() as socavon \gset

select tests.login(:'vecina');
select public.submit_claim(:'socavon', 3, 'ALTA', 'Socavón que corta la calle', -31.37, -64.517,
  p_contact => '3541 610200',
  p_photo_paths => array[(select tests.upload(:'vecina' || '/' || :'socavon' || '/1.jpg'))]);
select is((select count(*)::int from public.my_staff_profile()), 0, 'un vecino no es personal');
select is((select count(*)::int from public.staff_claims), 0, 'ni ve la bandeja');

select tests.login(:'agente');
select results_eq(
  'select display_name, role, area_name from public.my_staff_profile()',
  $$values ('Ana Agente'::text, 'AGENTE'::public.staff_role, 'Obras Públicas'::text)$$,
  'perfil del agente'
);
select results_eq(
  format('select contact, followers, round(latitude::numeric, 2) from public.staff_claims where id = %L', :'socavon'),
  $$values ('3541 610200'::text, 0, -31.37::numeric)$$,
  'el área ve contacto, vecinos sumados y ubicación'
);
select throws_ok(format('select public.assign_claim(%L, %L)', :'socavon', :'agente'), 'P0001', 'FORBIDDEN',
  'el agente no asigna');
select throws_ok(format($$select public.mark_mitigated(%L, '')$$, :'socavon'), 'P0001', 'PHOTO_REQUIRED',
  'zona asegurada exige foto');
select throws_ok(
  format($$select public.mark_mitigated(%L, %L)$$, :'socavon', :'vecina' || '/' || :'socavon' || '/1.jpg'),
  'P0001', 'PHOTO_NOT_UPLOADED', 'la foto tiene que ser del agente'
);
select lives_ok(
  format($$select public.mark_mitigated(%L, %L, 'Vallado y cinta')$$, :'socavon',
         (select tests.upload(:'agente' || '/' || :'socavon' || '/valla.jpg'))),
  'marca zona asegurada con foto'
);
select isnt((select mitigated_at from public.claims where id = :'socavon'), null, 'detiene la alarma de la medida');
select throws_ok(format($$select public.mark_mitigated(%L, 'x')$$, :'socavon'), 'P0001', 'ALREADY_MITIGATED',
  'no se marca dos veces');
select throws_ok(format('select public.add_claim_note(%L)', :'socavon'), 'P0001', 'REASON_REQUIRED', 'nota vacía');
select lives_ok(format($$select public.add_claim_note(%L, null, 'Llevar retroexcavadora')$$, :'socavon'), 'nota interna');

select tests.login(:'supervisor');
select is((select count(*)::int from public.area_staff(3)), 2, 'el supervisor ve su equipo');
select lives_ok(format('select public.assign_claim(%L, %L)', :'socavon', :'agente'), 'asigna al agente');
select is((select assignee_name from public.staff_claims where id = :'socavon'), 'Ana Agente', 'la bandeja muestra a quién');
select throws_ok(format('select public.assign_claim(%L, %L)', :'socavon', :'otra'), 'P0001', 'INVALID_ASSIGNEE',
  'no se asigna a alguien de otra área');

select tests.login(:'agente');
select public.change_claim_status(:'socavon', 'EN_CURSO');
select throws_ok(format($$select public.resolve_claim(%L, '')$$, :'socavon'), 'P0001', 'REASON_REQUIRED',
  'resolver exige nota');
select is(
  public.resolve_claim(:'socavon', 'Se rellenó y compactó', (select tests.upload(:'agente' || '/' || :'socavon' || '/fin.jpg'))),
  'RESUELTO'::public.claim_status,
  'resuelve con nota y foto de cierre'
);
select is((select count(*)::int from public.claim_photos where claim_id = :'socavon'), 3, 'antes, medida y después');

select tests.login(:'vecina');
select is(
  (select array_agg(kind order by id) from public.claim_timeline where claim_id = :'socavon'),
  array['STATUS', 'MITIGATED', 'STATUS', 'STATUS'],
  'el vecino ve la zona asegurada y los cambios, no las notas internas ni la asignación'
);

select tests.logout();
-- Un reclamo vencido hace 3 días genera alerta al área y escalamiento.
select gen_random_uuid() as viejo \gset
select tests.login(:'vecina');
select public.submit_claim(:'viejo', 3, 'MEDIA', 'Calle de tierra intransitable', -31.37, -64.517);
select tests.logout();
update public.claims set due_at = now() - interval '3 days' where id = :'viejo';
select is(public.escalate_claims() >= 2, true, 'escala los vencidos');

select tests.login(:'admin');
select results_eq(
  $$select area_name, open_count, overdue_count, resolved_count, high_reclassified_pct
    from public.area_performance(now() - interval '1 day', now() + interval '1 day') where area_id = 3$$,
  -- Sin altas confirmadas en el período, el % de reclasificadas queda vacío (no 0).
  $$values ('Obras Públicas'::text, 1, 1, 1, null::numeric)$$,
  'el tablero coincide con los datos'
);

select * from finish();
rollback;
