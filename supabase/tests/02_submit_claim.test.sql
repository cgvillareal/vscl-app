begin;
\ir 00_helpers.psql
select plan(16);

select tests.new_user('vecina@example.org') as vecina \gset
select gen_random_uuid() as c1, gen_random_uuid() as c2, gen_random_uuid() as c3 \gset
select tests.upload(:'vecina' || '/' || :'c1' || '/1.jpg') as foto1 \gset

select tests.login(:'vecina');

-- Luminaria (tipo 1) exige foto.
select throws_ok(
  format($$select * from public.submit_claim(%L, 1, 'MEDIA', 'Columna apagada hace tres días', -31.37, -64.52)$$, :'c1'),
  'P0001', 'PHOTO_REQUIRED', 'luminaria sin foto no se acepta'
);
select throws_ok(
  format($$select * from public.submit_claim(%L, 1, 'MEDIA', 'Columna apagada hace tres días', -31.37, -64.52,
           p_photo_paths => array['otra/%s/1.jpg'])$$, :'c1', :'c1'),
  'P0001', 'PHOTO_NOT_UPLOADED', 'la foto tiene que estar en la carpeta del usuario'
);
select throws_ok(
  format($$select * from public.submit_claim(%L, 7, 'ALTA', 'Música muy fuerte toda la noche', -31.37, -64.52)$$, :'c2'),
  'P0001', 'SEVERITY_NOT_ALLOWED', 'ruidos molestos no ofrece alta'
);
select throws_ok(
  format($$select * from public.submit_claim(%L, 2, 'ALTA', 'Pozo enorme en la esquina', -31.37, -64.52)$$, :'c2'),
  'P0001', 'PHOTO_REQUIRED', 'alta exige foto aunque el tipo no la pida'
);
select throws_ok(
  format($$select * from public.submit_claim(%L, 3, 'BAJA', 'corto', -31.37, -64.52)$$, :'c2'),
  'P0001', 'DESCRIPTION_LENGTH', 'descripción de menos de 10 caracteres'
);
select throws_ok(
  format($$select * from public.submit_claim(%L, 3, 'BAJA', 'Calle rota en Buenos Aires', -34.60, -58.38)$$, :'c2'),
  'P0001', 'OUT_OF_AREA', 'coordenadas lejos de la localidad'
);

select results_eq(
  format($$select status, area_name from public.submit_claim(%L, 1, 'MEDIA', '  Columna apagada hace tres días ', -31.37, -64.52,
           p_reference => 'frente a la escuela', p_photo_paths => array[%L])$$, :'c1', :'foto1'),
  $$values ('ASIGNADO'::public.claim_status, 'Servicios Públicos'::text)$$,
  'con área por defecto entra asignado'
);
select matches(
  (select code from public.claims where id = :'c1'), '^R-\d{4}-\d{6}$', 'código R-AAAA-NNNNNN'
);
select is((select severity from public.claims where id = :'c1'), 'MEDIA'::public.claim_severity, 'la severidad vigente copia la del vecino');
select is((select severity_confirmed from public.claims where id = :'c1'), false, 'sin confirmar por el área');
select is((select count(*)::int from public.claim_photos where claim_id = :'c1'), 1, 'guarda la foto');
select is((select count(*)::int from public.claim_timeline where claim_id = :'c1'), 1, 'primer evento en el historial');

select results_eq(
  format($$select code from public.submit_claim(%L, 1, 'MEDIA', 'Columna apagada hace tres días', -31.37, -64.52,
           p_photo_paths => array[%L])$$, :'c1', :'foto1'),
  format($$select code from public.claims where id = %L$$, :'c1'),
  'reintentar con el mismo id devuelve el mismo reclamo'
);

select is(
  (select status from public.submit_claim(:'c3', 9, 'BAJA', 'Hay un cartel caído en la plaza', -31.37, -64.52)),
  'RECIBIDO'::public.claim_status,
  '“Otros” queda en recibido para triage'
);

-- Tope de 5 por día.
select public.submit_claim(gen_random_uuid(), 3, 'BAJA', 'Cordón cuneta roto ' || n, -31.37, -64.52) from generate_series(1, 3) n;
select throws_ok(
  $$select * from public.submit_claim(gen_random_uuid(), 3, 'BAJA', 'Sexto reclamo del día', -31.37, -64.52)$$,
  'P0001', 'DAILY_LIMIT', 'el sexto reclamo del día se rechaza'
);

select tests.logout();
select throws_ok(
  $$select * from public.submit_claim(gen_random_uuid(), 3, 'BAJA', 'Sin sesión no se puede', -31.37, -64.52)$$,
  'P0001', 'NOT_AUTHENTICATED', 'sin sesión no se puede reclamar'
);

select * from finish();
rollback;
