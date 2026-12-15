begin;
\ir 00_helpers.psql
select plan(19);

select tests.new_user('vecina@example.org') as vecina, tests.new_user('vecino@example.org') as vecino,
       tests.new_user('agente@example.org') as agente, tests.new_user('supervisor@example.org') as supervisor,
       tests.new_user('admin@example.org') as admin, tests.new_user('luz@example.org') as luz \gset
insert into public.staff (user_id, area_id, role, display_name) values
  (:'agente', 3, 'AGENTE', 'Ana'), (:'supervisor', 3, 'SUPERVISOR', 'Sergio'),
  (:'admin', null, 'ADMIN', 'Secretaría'), (:'luz', 2, 'AGENTE', 'Otra área');
select gen_random_uuid() as bache \gset

-- Tokens
select tests.login(:'vecina');
select throws_ok($$select public.register_device_token('  ', 'VECINO')$$, 'P0001', 'INVALID_TOKEN', 'token vacío');
select throws_ok($$select public.register_device_token('t-x', 'OTRA')$$, 'P0001', 'INVALID_APP', 'app desconocida');
select public.register_device_token('t-vecina', 'VECINO');
select tests.login(:'vecino');
select public.register_device_token('t-vecino', 'VECINO');
select tests.login(:'agente');
select public.register_device_token('t-agente', 'GESTION');
select tests.login(:'supervisor');
select public.register_device_token('t-supervisor', 'GESTION');
select tests.login(:'admin');
select public.register_device_token('t-admin', 'GESTION');
select tests.login(:'luz');
select public.register_device_token('t-luz', 'GESTION');

-- El teléfono compartido pasa a otra cuenta.
select tests.login(:'vecino');
select public.register_device_token('t-compartido', 'VECINO');
select tests.login(:'vecina');
select public.register_device_token('t-compartido', 'VECINO');
select is((select user_id from public.device_tokens where token = 't-compartido'), :'vecina'::uuid,
  'el token queda en la última cuenta que lo registró');
select public.unregister_device_token('t-compartido');
select is((select count(*)::int from public.device_tokens where token = 't-compartido'), 0, 'se da de baja');

-- Alta del reclamo y un vecino que se suma.
select public.submit_claim(:'bache', 2, 'MEDIA', 'Bache grande frente a la plaza', -31.37, -64.517,
  p_photo_paths => array[(select tests.upload(:'vecina' || '/' || :'bache' || '/1.jpg'))]);
select tests.login(:'vecino');
select public.join_claim(:'bache');

select throws_ok('select * from public.push_targets_for_event(1)', '42501', null, 'la app no consulta destinatarios');
select tests.logout();

select results_eq(
  format($$select token, channel from public.push_targets_for_event(
    (select max(id) from public.claim_events where claim_id = %L and from_status is null)) order by token$$, :'bache'),
  $$values ('t-agente'::text, 'GESTION'::text), ('t-supervisor', 'GESTION')$$,
  'el alta avisa al área, no a otras áreas ni a quien lo cargó'
);

select tests.login(:'agente');
select public.change_claim_status(:'bache', 'EN_CURSO');
select tests.logout();
select results_eq(
  format($$select token, channel, status::text from public.push_targets_for_event(
    (select max(id) from public.claim_events where claim_id = %L)) order by token$$, :'bache'),
  $$values ('t-vecina'::text, 'MIS_RECLAMOS'::text, 'EN_CURSO'::text), ('t-vecino', 'MIS_RECLAMOS', 'EN_CURSO')$$,
  'el cambio de estado avisa a quien lo hizo y a quien se sumó'
);

select tests.login(:'agente');
select public.add_claim_note(:'bache', null, 'Pedir asfalto');
select tests.logout();
select is(
  (select count(*)::int from public.push_targets_for_event((select max(id) from public.claim_events where claim_id = :'bache'))),
  0, 'una nota interna no avisa a nadie'
);

-- Calificación
select tests.login(:'vecina');
select throws_ok(format('select public.rate_claim(%L, 5)', :'bache'), 'P0001', 'NOT_RESOLVED', 'solo resueltos');
select tests.login(:'agente');
select public.resolve_claim(:'bache', 'Bacheado');
select tests.login(:'vecino');
select throws_ok(format('select public.rate_claim(%L, 5)', :'bache'), 'P0001', 'NOT_FOUND', 'quien se sumó no califica');
select tests.login(:'vecina');
select throws_ok(format('select public.rate_claim(%L, 6)', :'bache'), 'P0001', 'INVALID_RATING', 'de 1 a 5');
select lives_ok(format($$select public.rate_claim(%L, 4, '  Rápido, pero quedó un desnivel ')$$, :'bache'), 'la autora califica');
select results_eq(
  format('select rating, rating_comment from public.citizen_claims where id = %L', :'bache'),
  $$values (4::smallint, 'Rápido, pero quedó un desnivel'::text)$$,
  'y la ve en su lista, con el comentario'
);
select tests.login(:'supervisor');
select results_eq(
  format('select rating, rating_comment from public.staff_claims where id = %L', :'bache'),
  $$values (4::smallint, 'Rápido, pero quedó un desnivel'::text)$$,
  'el área ve la calificación y el comentario'
);
select tests.login(:'vecina');
select public.change_claim_status(:'bache', 'REABIERTO', 'Se volvió a hundir');
select results_eq(
  format('select rating, rating_comment from public.claims where id = %L', :'bache'),
  $$values (null::smallint, null::text)$$,
  'reabrir borra la calificación'
);
select tests.logout();
select results_eq(
  format($$select token from public.push_targets_for_event(
    (select max(id) from public.claim_events where claim_id = %L)) order by token$$, :'bache'),
  $$values ('t-vecino'::text)$$,
  'la reapertura avisa a quien se sumó, no a quien reabrió'
);

-- Alertas de plazos
insert into public.staff_alerts (claim_id, kind, area_id, due_at)
values (:'bache', 'OVERDUE', 3, now()), (:'bache', 'ESCALATED', 3, now());
select results_eq(
  $$select token, channel from public.push_targets_for_alert((select id from public.staff_alerts where kind = 'OVERDUE'))$$,
  $$values ('t-supervisor'::text, 'GESTION'::text)$$,
  'vencido: al supervisor del área'
);
select results_eq(
  $$select token from public.push_targets_for_alert((select id from public.staff_alerts where kind = 'ESCALATED'))$$,
  $$values ('t-admin'::text)$$,
  'escalado: a la Secretaría de Gobierno'
);
select is(
  (select count(*)::int from public.push_targets_for_event(-1)), 0, 'un evento inexistente no avisa a nadie'
);

select * from finish();
rollback;
