# Fase 6 · VSCL Gestión

Fecha: 2026-12-16.

## Qué hay

| Módulo | Contenido |
|---|---|
| `supabase/` | Migración `20261216000100_gestion.sql`: vistas del personal, acciones, alertas con `pg_cron` y métricas del tablero. Tests en `05_gestion.test.sql` |
| `core:claims:domain` | Roles, acciones válidas por rol y estado, orden y filtros de la bandeja, resumen, totales del tablero y período mensual |
| `core:claims:data` | Login con e-mail del personal, perfil guardado, bandeja, acciones (con subida de fotos) y lecturas para el tablero |
| `feature:claims-admin` | Login, Bandeja (boceto 11), Detalle y acciones (boceto 12), Mapa de abiertos y Tablero (boceto 13) |
| `app-gestion` | Tema pizarra, login o pestañas según la sesión, configuración de Supabase desde `local.properties` |

## Cómo dar de alta al personal

1. Aplicar la migración nueva: `supabase db push`.
2. En el panel de Supabase: *Authentication → Users → Add user → Create new user*, con e-mail y contraseña. Marcar *Auto Confirm User*.
3. En el *SQL Editor*, darle rol y área:
   ```sql
   insert into public.staff (user_id, area_id, role, display_name)
   select id, 3, 'SUPERVISOR', 'Nombre Apellido' from auth.users where email = 'persona@ejemplo.org';
   ```
   - Áreas: 1 Mesa de entradas, 2 Servicios Públicos, 3 Obras Públicas, 4 Guardia Urbana, 5 Industria y Comercio.
   - Roles: `AGENTE`, `SUPERVISOR`, `MESA_ENTRADAS`, `ADMIN`. Mesa de entradas y admin van con `area_id` nulo.
4. Para quitar el acceso: `update public.staff set active = false where user_id = …`. La app lo detecta al abrir y vuelve al login.

La app de Gestión usa la misma `supabase.url` y `supabase.anonKey` que la del vecino.

## Acciones (boceto 12)

Cada acción es un RPC que valida rol, transición y motivo en el servidor. La app muestra solo los botones que el rol puede usar en ese estado, con la misma tabla que `change_claim_status`.

| Acción | Quién | Pide |
|---|---|---|
| Confirmar severidad | Supervisor, mesa, admin | — |
| Ajustar severidad | Supervisor, mesa, admin | Severidad nueva y motivo (lo ve el vecino) |
| Tomar / Retomar | Todos | — |
| Zona asegurada | Todos, en altas sin medida | Foto obligatoria, nota opcional |
| Pausar | Todos | Motivo |
| Resolver | Todos | Nota obligatoria, foto de cierre opcional (antes y después) |
| Asignar a un agente | Supervisor, mesa, admin | Agente del área (`area_staff`) |
| Derivar | Supervisor, mesa, admin | Otra área y motivo |
| Asignar a un área (triage) | Supervisor, mesa, admin | Área y nota opcional |
| Rechazar | Supervisor, mesa, admin | Motivo |
| Reabrir | Admin (≤ 7 días) | Motivo |
| Nota | Todos | Texto; puede ser interna (el vecino no la ve) |

Las fotos del personal se suben a `claim-photos/{agente}/{reclamo}/…`. `attach_staff_photo` verifica que el archivo exista en la carpeta de quien llama antes de asociarlo al reclamo.

## Plazos y alertas

- `escalate_claims()` corre cada hora con `pg_cron` y registra en `staff_alerts`:
  - `OVERDUE`: venció la resolución (aviso al supervisor del área).
  - `ESCALATED`: lleva 48 h vencido (aviso a la Secretaría de Gobierno, rol admin).
  - `HIGH_UNANSWERED`: un alto sin primera respuesta pasadas las 2 h.
- En espera no vence: el reloj está detenido.
- Cada alerta se registra una vez por vencimiento. Si el plazo se recalcula (derivación, ajuste de severidad) y vuelve a vencer, hay alerta nueva.
- **El push de esas alertas llega en la Fase 7**, con un webhook sobre `staff_alerts`, igual que `notify-claim` sobre `claim_events`.

## Bandeja (boceto 11)

- **Orden:** severidad, después vencimiento, después vecinos sumados (`InboxOrder`).
- **Filtros:** severidad, vencidos, sin tomar, sin confirmar y ver cerrados (los del último mes).
- **Urgencia en texto:** en orden de prioridad, “Asegurar zona en 18 h”, “Responder en 1 h”, “Vencido hace 2 d”, “Vence en 21 d” o “En espera: plazo detenido”. Lo vencido además va en rojo y negrita.
- **“Sin confirmar”:** aparece si el área no confirmó la severidad, o si un vecino que se sumó marcó una mayor.

## Tablero (boceto 13)

Lo calcula la función `area_performance(desde, hasta)`. Cada rol ve solo sus áreas; mesa y admin ven todas. La vista `v_area_performance` muestra el mes en curso.

- **Estado actual:** abiertos y vencidos.
- **Del mes elegido:** primera respuesta promedio en horas, días promedio de resolución por área, porcentaje en plazo y calificación (la carga el vecino desde la Fase 7).
- **Control de altas:** zona asegurada en ≤ 24 h y altas reclasificadas.
- **Totales:** los porcentajes y promedios se ponderan por la cantidad de reclamos de cada área.

## Decisiones

- **La bandeja no se guarda en el teléfono.** Tiene teléfonos y e-mails de vecinos. Vive en memoria y se recarga al abrir; el perfil del agente sí se guarda, para poder abrir la app sin conexión.
- **Login sin usuarios anónimos.** En Gestión, `SupabaseAuth` no crea usuarios: sin sesión, las llamadas fallan y la app vuelve al login. Si el servidor dice que ya no es personal activo, la sesión se cierra.
- **Vistas con filtro explícito.** `staff_claims` y `staff_claim_events` corren como su dueño, para poder mostrar el contacto, que el vecino seguidor no ve. Filtran con `staff_can_access(area_id)`, la misma función que usa la RLS.
- **Mapa sin agrupar.** Muestra los abiertos con los filtros de la bandeja. Con decenas de reclamos alcanza; si crecen, se agrupan los cercanos (pendiente).
- **Tablero con pestañas propias.** La barra superior aparece solo en el detalle: Bandeja y Tablero ya tienen su encabezado (área y rol, período).

## Pendiente

- **Correr `supabase test db`.** Son 5 archivos y 76 pruebas. Siguen sin ejecutarse porque en esta máquina no hay Docker.
- **Fase 7:**
  - Push de alertas y de reclamos nuevos al canal “Gestión”, y de altas al canal “Urgentes”.
  - Deep link al detalle (`AdminClaimDestination`).
- **Configuración desde la app (rol admin):** áreas, tipos, plazos y usuarios. Por ahora se editan en el panel de Supabase, como prevé el plan.
- **Agrupar marcadores cercanos en el mapa.**
- **Quién atiende las altas fuera de horario.** Falta que lo defina la municipalidad.

## Cobertura (Kover, líneas)

| Módulo | Cobertura |
|---|---|
| `core:claims:domain` | 96 % |
| `core:claims:data` | 88 % |
| `feature:claims-admin` | 87 % |
