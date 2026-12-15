begin;
select plan(9);

select is(
  public.add_business_days('2026-11-16 09:00-03', 1),
  '2026-11-17 09:00-03'::timestamptz,
  'un día hábil después conserva la hora'
);
select is(
  public.add_business_days('2026-11-13 18:00-03', 1),
  '2026-11-16 18:00-03'::timestamptz,
  'del viernes salta al lunes'
);
select is(
  public.add_business_days('2026-12-24 10:00-03', 1),
  '2026-12-28 10:00-03'::timestamptz,
  'saltea Navidad y el fin de semana'
);
select is(public.add_business_days('2026-11-16 09:00-03', 0), '2026-11-16 09:00-03'::timestamptz, 'cero días no mueve');

-- Bache (tipo 2): 1ra respuesta 48 h, resolución 15 días hábiles.
select is(
  (select first_response_due_at from public.claim_due_dates(2, 'MEDIA', '2026-12-01 09:00-03')),
  '2026-12-03 09:00-03'::timestamptz,
  'media: primera respuesta con el plazo del tipo'
);
select is(
  (select first_response_due_at from public.claim_due_dates(2, 'BAJA', '2026-12-01 09:00-03')),
  '2026-12-05 09:00-03'::timestamptz,
  'baja: doble del plazo del tipo'
);
select is(
  (select first_response_due_at from public.claim_due_dates(2, 'ALTA', '2026-12-01 09:00-03')),
  '2026-12-01 11:00-03'::timestamptz,
  'alta: 2 horas'
);
select is(
  (select mitigation_due_at from public.claim_due_dates(2, 'ALTA', '2026-12-01 09:00-03')),
  '2026-12-02 09:00-03'::timestamptz,
  'alta: zona asegurada en 24 h'
);
select is(
  (select mitigation_due_at from public.claim_due_dates(2, 'BAJA', '2026-12-01 09:00-03')),
  null,
  'baja: sin medida inmediata'
);

select * from finish();
rollback;
