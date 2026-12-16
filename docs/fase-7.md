# Fase 7 · Push y pulido

Fecha: 2026-12-15 (en curso).

## Qué hay

| Módulo | Contenido |
|---|---|
| `supabase/` | Migración `20261217000100_push.sql`: registro de tokens, calificación con comentario, destinatarios de cada aviso. Edge Function `functions/notify-claim`. Tests en `06_push_and_rating.test.sql` |
| `core:notifications` | Firebase sin `google-services`, lectura del mensaje, texto de cada aviso, canales, notificación con deep link y `VsclMessagingService` |
| `core:claims:data` | Alta y baja del token (`device_tokens`), `RegisterPushTokenWorker`, `SyncClaimWorker`, calificar, reabrir y fotos del antes y después. Room v6 |
| `feature:claims` | Reclamo resuelto (boceto 10) y permiso de notificaciones después del primer reclamo |
| `app`, `app-gestion` | Canales, módulo de avisos, deep links `vscl://reclamos/{id}` y `vscl-gestion://reclamos/{id}` |

## Cómo se arma un aviso

1. Una fila nueva en `claim_events` (cambio de estado, severidad, zona asegurada, nota) o en `staff_alerts` (plazos, cada hora con `pg_cron`).
2. El Database Webhook llama a `notify-claim`.
3. La función pide los destinatarios a `push_targets_for_event` o `push_targets_for_alert` y manda a cada token un **mensaje de datos** por FCM HTTP v1. Borra los tokens que FCM rechaza.
4. En el teléfono, `VsclMessagingService` arma el texto con los recursos de la app, lo muestra en su canal y, en la app del vecino, encola `SyncClaimWorker`.
5. Tocar el aviso abre el detalle del reclamo, aunque la app ya esté abierta.

Quién recibe qué:

| Origen | Vecino (autor y quienes se sumaron) | Personal |
|---|---|---|
| Alta del reclamo | — (lo hizo él) | Agentes y supervisores del área; mesa de entradas si es “Otros” |
| Cambio de estado, severidad, zona asegurada | Sí, menos quien hizo el cambio | — |
| Nota | Solo si tiene texto público | — |
| `OVERDUE` | — | Supervisores del área |
| `ESCALATED` (48 h vencido) | — | Admin (Secretaría de Gobierno) |
| `HIGH_UNANSWERED` | — | Agentes y supervisores del área |

Canales: **Mis reclamos** (vecino), **Gestión** (personal) y **Urgentes** (todo lo de severidad alta, con importancia alta). El aviso siempre dice la severidad en texto.

El vecino registra su teléfono recién cuando envía el primer reclamo (antes no tiene sesión y no se crea un usuario anónimo solo para eso). El personal lo registra al entrar y lo da de baja al salir.

## Configuración

### Firebase

1. Crear un proyecto en la [consola de Firebase](https://console.firebase.google.com/) (plan Spark, gratuito) y agregar dos apps Android: `ar.gob.santacruzdellago.vscl` y la de Gestión.
2. De cada `google-services.json` copiar los datos públicos a `local.properties` (no se versiona; el archivo JSON tampoco):
   ```properties
   firebase.projectId=<project_id>
   firebase.senderId=<project_number>
   firebase.apiKey=<current_key>
   firebase.appId.vecino=<mobilesdk_app_id de la app del vecino>
   firebase.appId.gestion=<mobilesdk_app_id de Gestión>
   ```
   Sin estos datos las apps compilan y funcionan igual, sin avisos.
3. *Configuración del proyecto → Cuentas de servicio → Generar nueva clave privada*. Ese JSON **es un secreto**: no se versiona ni se manda por chat.

### Supabase

1. `supabase db push` para aplicar la migración nueva.
2. Secreto de la función y despliegue:
   ```sh
   supabase secrets set FCM_SERVICE_ACCOUNT="$(cat ruta/a/la-cuenta-de-servicio.json)"
   supabase functions deploy notify-claim
   ```
   `SUPABASE_URL` y `SUPABASE_SERVICE_ROLE_KEY` los pone Supabase solo.
3. Dos Database Webhooks (*Database → Webhooks → Create*), uno por tabla:
   - Tabla `claim_events`, evento **Insert**, tipo **Supabase Edge Functions**, función `notify-claim`.
   - Tabla `staff_alerts`, igual.
   En *HTTP Headers* agregar `Authorization: Bearer <service_role key>` (el panel lo ofrece con *Add auth header with service key*): la función exige JWT.

### Probar

1. Abrir la app del vecino, enviar un reclamo y aceptar el permiso de notificaciones.
2. Con una cuenta del personal, tomar el reclamo en Gestión.
3. Debería llegar “Bache · R-2026-… — Están trabajando en tu reclamo.” en menos de un minuto. Si no llega: *Edge Functions → notify-claim → Logs*.

## Reclamo resuelto (boceto 10)

- **Antes y después:** primera foto del vecino y primera foto de cierre, con URLs firmadas de 10 minutos. No se guardan en el teléfono.
- **Calificación:** de 1 a 5 estrellas con comentario opcional (hasta 500 caracteres). Solo quien hizo el reclamo; la puede cambiar mientras siga resuelto. Cada estrella es un botón de 48 dp que TalkBack lee como “3 de 5 estrellas, Elegida”.
- **En Gestión:** el detalle muestra “Calificación del vecino” con el puntaje en texto (“4 de 5 estrellas”) y el comentario, o “Sin comentario.”.
- **Reabrir:** quien hizo el reclamo, hasta 7 días después de resuelto; el botón dice cuántos días quedan. El motivo es opcional y lo ve el área. Al reabrir se borra la calificación.

## Pendiente de esta fase

- **Correr los tests pgTAP** (`supabase test db`): siguen sin ejecutarse porque esta máquina no tiene Docker. Incluye `06_push_and_rating`.
- Probar el circuito completo con un proyecto real de Firebase y Supabase (paso “Probar”).
- Pasar Accessibility Scanner y TalkBack en un teléfono real: la pasada de esta fase se hizo sobre el código y los tests JVM (no había dispositivo conectado).

## Accesibilidad y tema oscuro

**Qué se corrigió**
- **Tema oscuro completo.** Los esquemas solo definían primario y secundario: el resto (contenedores, superficies, contornos) caía en los violetas por defecto de Material 3, visibles en banners, chips y diálogos. Ahora cada app tiene esquema claro y oscuro completos, con neutros levemente azulados.
- **Severidad en oscuro.** El punto rojo de “Alta” quedaba en 2,86:1 sobre el fondo oscuro (mínimo 3:1). En oscuro los acentos son más claros y los chips, oscuros con texto claro (`LocalSeverityPalette`).
- **Mapas.** Los tiles de OSM son claros en los dos temas: los pines usan siempre los colores de marca del tema claro (`MapColors`); antes, en oscuro, salían celeste y verde pálidos.
- **Ventana.** Tema de ventana día/noche en las dos apps: sin destello blanco al abrir en modo oscuro.
- **TalkBack.** El botón “Nuevo reclamo” se leía solo como “Botón” (el texto del botón extendido no llegaba a la semántica). Las tarjetas de avisos, accesos rápidos y alojamientos se anuncian como botones. Los títulos de la barra superior son encabezados.
- **Área táctil.** El botón para quitar una foto del formulario mide 48 dp.

**Cómo se controla**
- `ThemeTest` verifica los contrastes de todos los roles en las dos apps y los dos temas: texto ≥ 4,5:1, contornos y acentos ≥ 3:1, y ningún violeta por defecto.
- `AccessibilityChecks` (`core:testing`) corre al final de cada test de Compose: todo lo que se toca o se escribe tiene nombre para TalkBack y al menos 48 dp de área táctil. El Accessibility Test Framework de Google no reporta nada bajo Robolectric, por eso el chequeo es propio. Compose ya amplía a 48 dp el área táctil de todo lo que tiene clic; el chequeo de nombres es el que encuentra problemas.
- El seguimiento del vecino y el detalle de Gestión tienen tests en tema oscuro con la letra al 200 %.

## Decisiones

- **Mensajes de datos, no de notificación.** El servidor manda datos (tipo de evento, estado, severidad, código) y la app arma el texto: se traduce, se prueba con tests y la Edge Function queda sin lógica.
- **Los destinatarios los decide SQL.** `push_targets_for_*` (solo `service_role`) aplica las mismas reglas que la RLS; los tests pgTAP las cubren.
- **Esquemas distintos por app** (`vscl://` y `vscl-gestion://`): si las dos apps están en el mismo teléfono, el aviso abre la correcta sin preguntar. Además el `PendingIntent` fija el paquete.
- **Un aviso por reclamo:** el más nuevo reemplaza al anterior en la barra.
