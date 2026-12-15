# Fase 5 · Reclamos del vecino

Fecha: 2026-12-15.

## Qué hay

| Módulo | Contenido |
|---|---|
| `supabase/` | Esquema, configuración inicial (áreas, tipos, severidades, feriados 2026–2027), lógica (plazos, alta, duplicados, estados, severidad), seguridad (RLS, vistas, bucket) y tests pgTAP |
| `core:claims:domain` | Kotlin puro: estados y transiciones, severidad, validación del formulario por paso, semáforo del plazo, zona de la localidad |
| `core:claims:data` | Cliente de Supabase sobre Ktor (Auth anónimo, PostgREST, Storage), cola offline en Room, envío con WorkManager, fotos sin EXIF |
| `core:database` | Versión 5: `claim_types`, `claims`, `claim_photos`, `claim_events` |
| `core:datastore` | DataStore de preferencias de la app (guarda la sesión anónima) |
| `core:location` | Fused Location (una lectura) y Nominatim (1 consulta/s, caché) |
| `feature:claims` | Mis reclamos, formulario de 3 pasos, aviso de emergencia, duplicados y seguimiento (bocetos 4 a 8) |
| `app` | Pestaña Reclamos activa; la configuración de Supabase sale de `local.properties` |

## Cómo conectar el proyecto de Supabase

1. **Migraciones.** Con la [CLI de Supabase](https://supabase.com/docs/guides/cli) (no necesita Docker para esto):
   ```
   supabase login
   supabase link --project-ref <ref del proyecto>
   supabase db push
   ```
   Así se crean las tablas, las funciones, la RLS y el bucket `claim-photos`.
2. **Login anónimo.** En el panel: *Authentication → Sign In / Providers → Allow anonymous sign-ins*. El `config.toml` solo lo activa en la base local.
3. **App.** En `local.properties` (no se versiona):
   ```
   supabase.url=https://<ref>.supabase.co
   supabase.anonKey=<clave publishable o anon>
   ```
   Es la clave **pública**. La `service_role` o la `secret` nunca van en la app.

Sin esos dos valores la app compila igual: los reclamos quedan en la cola del teléfono y se envían cuando haya proyecto.

## Tests SQL

`supabase/tests` tiene 4 archivos pgTAP:

| Archivo | Qué cubre |
|---|---|
| `01_due_dates` | Días hábiles con feriados y multiplicadores por severidad |
| `02_submit_claim` | Alta, foto obligatoria, severidades permitidas, idempotencia, tope diario |
| `03_visibility` | RLS, duplicados, sumarse, notas internas ocultas, contacto oculto a seguidores |
| `04_status_and_severity` | Transiciones por rol, motivos obligatorios, ajuste de severidad |

Necesitan la base local (Docker):

```
supabase start
supabase test db
```

**Todavía no se ejecutaron** porque en esta máquina no hay Docker. Es lo primero que hay que correr antes de usar el backend en serio.

## Flujo de un reclamo

1. **El vecino completa los 3 pasos.** Cada paso valida lo suyo:
   - La severidad no viene elegida.
   - Alta muestra el aviso de emergencias y exige foto.
   - La ubicación tiene que tener una precisión de 50 m o menos, o el pin movido a mano.
   - Hay que aceptar el consentimiento.
2. **Antes de guardar se consulta `find_nearby_open_claim`:** busca uno abierto del mismo tipo a menos de 50 m.
   - Si hay uno ajeno, el vecino puede sumarse o decir que es otro problema.
   - Si es propio o ya lo sigue, se le ofrece abrirlo.
   - Sin conexión, el reclamo se guarda igual.
3. **El reclamo se guarda en Room como `PENDING`** con un id generado en el teléfono, y se agenda `SubmitClaimsWorker` (requiere conexión, con espera creciente).
4. **El worker sube primero las fotos** a `claim-photos/{usuario}/{reclamo}/n.jpg` **y después llama a `submit_claim`** con el mismo id.
   - Si se corta en el medio, reintentar no duplica nada: una foto que ya está se da por subida y el RPC es idempotente.
5. **Respuesta del servidor:**
   - Si lo acepta, la fila pasa a `SENT` con código, área y vencimiento.
   - Si lo rechaza por una regla (por ejemplo, el tope de 5 por día), queda `FAILED` con el motivo en texto y el vecino puede reintentar o descartar.

## Decisiones

- **Sin SDK de Supabase.** Alcanzan tres endpoints (Auth, PostgREST, Storage) sobre el `HttpClient` que ya existe, sin sumar dependencias. Un 401 renueva el token y reintenta una vez.
- **Sesión anónima.**
  - Se crea recién al enviar el primer reclamo o al buscar duplicados: abrir la pestaña no crea usuarios.
  - Si el token de renovación ya no sirve, se crea otro usuario. Los reclamos viejos quedan en el teléfono, pero ya no se actualizan. Vincular un e-mail queda para más adelante.
- **Privacidad (Ley 25.326).**
  - El contacto y el autor de un reclamo no son legibles para quien se suma: hay permisos por columna sobre `claims` y la app lee la vista `citizen_claims`.
  - Las notas internas no salen de `claim_events`: el vecino ve `claim_timeline`.
  - Las fotos se recomprimen y se les borra el EXIF, incluido el GPS: al servidor solo llega la ubicación del pin.
- **Pin fijo al centro del mapa.** El vecino mueve el mapa en lugar de arrastrar un marcador: es más fácil con un dedo, y “Usar mi ubicación” resuelve lo mismo con TalkBack.
- **Zona de la localidad.** El ejido no está publicado, así que la app avisa si el punto está a más de 6 km del centro, pero deja enviar. El servidor rechaza a más de 15 km.
- **Severidad con texto.**
  - Chips y tarjetas usan `SeverityBadge`, que siempre muestra color y nombre.
  - El semáforo del plazo dice “En plazo”, “Por vencer” o “Vencido” además del color.
- **Fotos de la cámara.** Se usa el contrato `TakePicture` con un `FileProvider` en la caché, así que no hace falta pedir permisos de almacenamiento ni de cámara.

## Pendiente

- Correr los tests pgTAP (ver arriba).
- **Teléfono de Guardia Urbana para el aviso de emergencia.** Hoy el aviso dice “pendiente de confirmar”. Va con el resto de `services.json`.
- **Pedir el permiso de notificaciones después del primer reclamo.** Queda para la Fase 7, junto con FCM.
- **Calificación, reabrir y antes/después (boceto 10).** Quedan para la Fase 7.
- **Ejido municipal real.** Hoy se usa un radio alrededor del centro; falta el polígono.

## Cobertura (Kover, líneas)

| Módulo | domain | presentation |
|---|---|---|
| claims | 99 % | 84 % |
