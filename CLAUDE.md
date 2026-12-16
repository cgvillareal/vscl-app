# App Municipal Villa Santa Cruz del Lago (VSCL)

App Android para vecinos de Villa Santa Cruz del Lago (Córdoba, Argentina) y una segunda app, **VSCL Gestión**, para el personal municipal. Plan completo en `docs/Proyecto_App_VSCL.pdf` (v1.3): relevamiento del sitio, arquitectura, reclamos con severidad, bocetos de las 13 pantallas y fases.

**Regla de oro del proyecto: usar solo APIs y servicios gratuitos.**

---

## Stack (no cambiar sin consultar)

- Kotlin 2.x, Coroutines, Flow
- Jetpack Compose + Material 3, Navigation Compose con rutas type-safe
- **MVVM**: AndroidX ViewModel + `StateFlow<UiState>` inmutable; eventos de una sola vez por `Channel`
- **Koin** (core, android, compose): un módulo Koin por feature y por core
- **Coil 3** (coil-compose, coil-network) con caché en disco y placeholder propio de sierras
- Ktor Client o Retrofit + OkHttp, kotlinx.serialization
- Room (con FTS4) + DataStore; WorkManager para sincronización
- Play Services Location; Photo Picker + contrato TakePicture (sin permisos amplios)
- osmdroid o MapLibre Native con tiles OSM (sin clave)
- AndroidX Browser (Custom Tabs) para pagos y PDFs
- **Tests:** JUnit 4, kotlinx-coroutines-test, Turbine, MockK, Robolectric, Compose UI Test; Kover ≥ 80 % en domain y presentation
- Calidad: ktlint, detekt, Android Lint; CI en GitHub Actions
- Versiones fijadas en `gradle/libs.versions.toml` (última estable al iniciar la Fase 0)

## Estructura de módulos

```
vscl-app/
├── app/                  # app del vecino: MainActivity, NavHost, startKoin
├── app-gestion/          # app VSCL Gestión (personal municipal)
├── baselineprofile/      # Baseline Profile y benchmark de arranque (corre en un dispositivo)
├── build-logic/          # convention plugins: android.library, feature, compose
├── core/
│   ├── designsystem/     # tema M3 (azul lago primario, verde sierras secundario), componentes
│   ├── network/          # HttpClient, serialización, Result/AppError
│   ├── database/         # Room: DAOs, entidades, FTS digesto, cola de reclamos
│   ├── datastore/
│   ├── location/         # FusedLocation + Georef / Nominatim
│   ├── claims/           # domain (Kotlin puro) y data (Supabase, cola offline): compartidos por las dos apps
│   ├── notifications/    # FCM, canales, deep links, registro de tokens
│   ├── common/           # dispatchers, UiText, extensiones
│   └── testing/          # fakes, MainDispatcherRule, builders
├── feature/
│   ├── home/  news/  services/  tourism/  digest/  map/   (data · domain · presentation)
│   ├── claims/           # formulario y seguimiento (vecino)
│   └── claims-admin/     # bandeja, detalle, acciones, tablero (gestión)
├── supabase/             # migraciones SQL, RLS, RPCs, edge functions, tests pgTAP
└── tools/scraper/        # Kotlin JVM + Jsoup, corre en GitHub Actions
```

## Reglas de arquitectura

- Clean Architecture por feature: `data` → `domain` ← `presentation`. `domain` es Kotlin puro.
- Un feature **nunca** depende de otro feature; lo compartido baja a `core`.
- Offline-first: la UI observa Room (fuente única de verdad); el repositorio refresca desde red y, si falla, se muestra caché con aviso no bloqueante.
- Errores tipados (`AppError.Network`, `NotFound`, `Unknown`) que la UI convierte en `UiText`.
- Composables: `XxxRoute` (con ViewModel) + `XxxScreen` sin estado, con previews.
- El ViewModel no conoce Compose ni `Context`.
- Fakes antes que mocks para repositorios.
- La severidad nunca se comunica solo con color: siempre con texto (Baja/Media/Alta).
- Accesibilidad: áreas táctiles de 48 dp, texto escalable, contraste AA. Los tests de Compose llevan la regla `AccessibilityChecks` (`core:testing`); los colores nuevos van en el tema con su par claro/oscuro y `ThemeTest` controla el contraste. Lo que se dibuja sobre el mapa usa `MapColors`.

## Datos del sitio santacruzdellago.gob.ar

WordPress + Elementor. **La app no scrapea desde el teléfono.** `tools/scraper` corre a diario en GitHub Actions, limpia los datos y publica JSON en GitHub Pages (`accommodations.json`, `gastronomy.json`, `ordinances.json`, `services.json` curado a mano y `meta.json`). La app los descarga con ETag.

Páginas: `/donde-alojarse-2026/` (26 alojamientos), `/donde-comer-2/` (14 locales), `/digesto/` (ordenanzas 2012–2026 en Google Drive). Pagos: portal externo `municipalidad.com/vscl` en Custom Tabs.

Fallas que el scraper debe normalizar:
- WhatsApp sin código de país (`wa.me/3541…`) → E.164 `+549…`.
- Enlaces vacíos (`wa.me/`) → ocultar la acción.
- Redes repetidas entre fichas (Lo del Chavo usa el Facebook de El Faro de Carpier) → marcar.
- Digesto: ORD 238-2019 repetida 7 veces y 221-2019 dos veces → deduplicar por (número, año, URL).
- Año mal rotulado (ORD 470 dice “2020” dentro de 2026; ORD 145 dice “2026” dentro de 2016) → tomar el año de la sección.
- Slugs inestables (“donde-alojarse - Copy”, “donde-comer-2”) → no depender del slug.
- Si la cantidad de fichas cae más de 30 %, el job falla y no publica.
- `/wp-json/wp/v2/posts` responde (verificado el 2026-12-14): los avisos salen de la WP REST API.
- ORD 192-2018 BIS y 184-2018 tienen el título como enlace → `url = null` y `BROKEN_LINK`.
- Enlaces cortos de Google Maps sin coordenadas → el scraper lee la redirección (`!3d<lat>!4d<lng>`), sin API con clave; si no resuelve, `UNRESOLVED_LOCATION`.

## APIs y servicios gratuitos

| Servicio | Uso |
|---|---|
| JSON propio en GitHub Pages | Turismo, digesto, servicios, avisos |
| WordPress REST del sitio (si está activa) | Avisos |
| Open-Meteo (sin clave) | Clima |
| Georef API (datos.gob.ar) | Normalizar direcciones |
| Nominatim (OSM) | Geocodificación inversa; máx. 1 req/s, User-Agent propio, cachear |
| Tiles OSM / OpenFreeMap | Mapa base con atribución |
| ArgentinaDatos | Feriados (plazos en días hábiles) |
| Supabase plan gratuito | Postgres + PostGIS, Storage, Auth, Edge Functions, pg_cron, Database Webhooks |
| Firebase Cloud Messaging HTTP v1 | Push |

Fuera de alcance: pasarelas de pago, Google Maps con clave, SMS.

## Dominio de reclamos (`core:claims`)

**Formulario del vecino** (3 pasos):
1. Tipo + severidad.
2. Fotos (hasta 3) + descripción (10–500 caracteres) + contacto opcional.
3. Ubicación con pin ajustable + referencia + consentimiento (Ley 25.326).

Funciona sin conexión: se guarda en Room y lo sube WorkManager (primero las fotos, después el reclamo). Si hay un reclamo abierto del mismo tipo a menos de 50 m, el vecino puede **sumarse** en lugar de crear otro.

**Tipos:** luminaria, bache, calle de tierra/cordón cuneta/socavón, residuos y poda, agua y desagües, animales sueltos, ruidos molestos, comercio sin habilitación, otros. Vienen del backend (`claim_types`).

**Severidad:** `BAJA | MEDIA | ALTA`.
- Obligatoria y sin valor preseleccionado.
- Alta exige foto y muestra un aviso con 911, Bomberos y Guardia Urbana.
- Ruidos molestos y comercio sin habilitación no ofrecen Alta.

| Severidad | 1ra respuesta | Resolución | Medida inmediata |
|---|---|---|---|
| Baja | plazo del tipo × 2 | plazo del tipo × 1,5 | — |
| Media | plazo del tipo | plazo del tipo | — |
| Alta | 2 h, 24/7 | plazo del tipo × 0,5 | “Zona asegurada” con foto en ≤ 24 h |

Los multiplicadores viven en la tabla `severity_rules`, no en el código.

**Quién decide la severidad:** la del vecino es `reported_severity`. La vigente es `severity` y solo la cambia el RPC `set_claim_severity` (supervisor o mesa de entradas), que exige un motivo visible para el vecino y recalcula los vencimientos.

**Estados y transiciones** (validar en el dominio y en el servidor):
```
RECIBIDO  → ASIGNADO, RECHAZADO
ASIGNADO  → EN_CURSO, DERIVADO, RECHAZADO
DERIVADO  → ASIGNADO, RESUELTO
EN_CURSO  → EN_ESPERA, RESUELTO
EN_ESPERA → EN_CURSO
RESUELTO  → REABIERTO (≤ 7 días)
REABIERTO → EN_CURSO
RECHAZADO → (terminal)
```
- Los tipos con área por defecto entran directo en ASIGNADO.
- Rechazar, derivar y pausar exigen un motivo.
- El reloj del plazo corre en días hábiles, se pausa en EN_ESPERA y se reinicia al derivar.
- Semáforo: verde si queda más del 50 % del plazo, amarillo si queda menos, rojo si venció.

**Áreas por defecto** (propuesta, a validar con ORD 468-2026):

| Tipo | Área | 1ra respuesta | Plazo base |
|---|---|---|---|
| Luminaria | Servicios Públicos | 24 h | 3 días hábiles |
| Bache | Obras Públicas | 48 h | 15 días hábiles |
| Calle de tierra / socavón | Obras Públicas | 48 h | 30 días hábiles |
| Residuos y poda | Servicios Públicos | 24 h | 5 días hábiles |
| Agua y desagües | Obras Públicas | 24 h | derivación en 48 h |
| Animales sueltos | Guardia Urbana | 4 h | 24 h |
| Ruidos molestos | Guardia Urbana | 4 h | 24 h |
| Comercio sin habilitación | Industria y Comercio | 72 h | 10 días hábiles |
| Otros | Mesa de entradas | 48 h | según el área |

**Roles en Gestión:**
- Agente: toma, marca zona asegurada, pausa y resuelve.
- Supervisor: además asigna, deriva, rechaza y ajusta la severidad.
- Mesa de entradas: hace el triage de “Otros” y reasigna reclamos de cualquier área.
- Admin: ve todo y edita la configuración.

## Backend Supabase (`supabase/`)

- Tablas: `areas`, `claim_types` (con `allowed_severities`, `severity_help` jsonb, `urgent_action`), `severity_rules`, `staff`, `claims`, `claim_photos` (VECINO/CIERRE), `claim_followers`, `claim_events` (kind: STATUS, SEVERITY, MITIGATED, NOTE), `device_tokens` (VECINO/GESTION).
- `claims.location` es `geography(point)`; el código tiene el formato `R-2026-000123`.
- Un trigger al insertar asigna el código, el área y los vencimientos, y copia `reported_severity` a `severity`.
- Nadie actualiza `claims` directamente: los cambios pasan por los RPC `change_claim_status` y `set_claim_severity`, que validan rol y transición e insertan en `claim_events` dentro de la misma transacción.
- RLS: el vecino ve sus reclamos y los que sigue; el personal, los de su área; el admin, todos. Las notas internas quedan ocultas al vecino mediante una vista.
- Bucket de fotos privado con URLs firmadas.
- Límite de 5 reclamos por día por usuario.
- `pg_cron` horario marca vencidos y escala al supervisor, y a la Secretaría de Gobierno a las 48 h. Las altas sin respuesta escalan a las 2 h.
- Vistas de métricas: `v_area_performance` (mes en curso) sobre la función `area_performance(desde, hasta)`.
- Gestión lee `staff_claims` y `staff_claim_events` (con contacto y notas internas, filtradas por área); las alertas de plazos quedan en `staff_alerts`. Alta del personal en `docs/fase-6.md`.
- Auth: vecino con login anónimo (opcionalmente vinculado a un e-mail); personal con e-mail.
- Derecho de supresión: `delete_my_data` borra la cuenta del vecino, su contacto y comentarios; el reclamo queda con un `citizen_id` al azar. Política en `docs/site/privacidad.html` (se publica en Pages).
- La app lee `supabase.url` y `supabase.anonKey` (clave pública) de `local.properties`; nunca se versionan. Guía en `docs/fase-5.md`.
- Tests SQL con pgTAP en la base local de Supabase.

## Push

Cada fila nueva de `claim_events` o de `staff_alerts` dispara un Database Webhook. La Edge Function `notify-claim` (TypeScript/Deno, unas 60 líneas, sin lógica de negocio) pide los destinatarios a `push_targets_for_event` / `push_targets_for_alert` (SQL), envía un mensaje de datos por FCM HTTP v1 y borra los tokens inválidos. El texto lo arma la app.

En Android, `VsclMessagingService` (`core:notifications`) muestra la notificación con deep link `vscl://reclamos/{id}` (Gestión: `vscl-gestion://reclamos/{id}`) y, en la app del vecino, encola `SyncClaimWorker`. Firebase se inicializa sin `google-services`, con datos de `local.properties`. Configuración en `docs/fase-7.md`.

Canales:
- “Mis reclamos” para el vecino.
- “Gestión” para el personal.
- “Urgentes” para los altos, con importancia máxima.

El permiso de notificaciones se pide después de enviar el primer reclamo.

## Pantallas (bocetos en el PDF, sección 10)

- **Vecino:**
  1. Inicio
  2. Turismo
  3. Digesto
  4. Reclamo paso 1 (tipo y severidad)
  5. Aviso de emergencia
  6. Reclamo paso 2 (fotos y descripción)
  7. Reclamo paso 3 (ubicación)
  8. Seguimiento
  9. Notificaciones
  10. Reclamo resuelto (antes/después, calificación, reabrir)
- **Gestión:**
  11. Bandeja (orden por severidad, después vencimiento, después vecinos sumados)
  12. Detalle y acciones
  13. Tablero

La app del vecino usa azul lago; Gestión usa pizarra (`#24394A`).

## Fases

| Fase | Contenido | Est. |
|---|---|---|
| **0 · Preparación** | Repo, módulos, convention plugins, catálogo de versiones, CI (lint, detekt, tests), verificar `/wp-json`, coordenadas de la localidad | 1 sem |
| 1 · Core + pipeline | core:network/database/designsystem/testing, scraper con tests, JSON en GitHub Pages | 2 sem |
| 2 · Inicio, servicios, avisos | Home, clima, feriados, avisos, llamadas/WhatsApp, pagos | 2 sem |
| 3 · Turismo y mapa | Listado, filtros, detalle, mapa OSM | 2 sem |
| 4 · Digesto | Room FTS, filtro por año, PDF | 1 sem |
| 5 · Reclamos (vecino) | Esquema Supabase, core:claims, formulario de 3 pasos, duplicados, cola offline, seguimiento | 3 sem |
| 6 · Gestión municipal | app-gestion, roles, bandeja, acciones, plazos, pg_cron, tablero | 3 sem |
| 7 · Push y pulido | FCM, notify-claim, canales, deep links, calificación, accesibilidad | 2 sem |
| 8 · Calidad y publicación | UI tests, R8, Baseline Profiles, privacidad, Play Store | 2 sem |

Cada fase cierra con build verde en CI y un APK interno. Publicación (firma, Baseline Profile, Play): `docs/fase-8.md`.

## Pendiente de validar con la municipalidad

- Nombres de áreas y responsables (ORD 468-2026), plazos y multiplicadores de severidad.
- Quién atiende los reclamos de severidad alta fuera de horario.
- Teléfonos de guardia urbana, ambulancia, registro civil, licencias y dispensario (`services.json`).
- Uso de la marca municipal; si no se acuerda, publicar como app comunitaria no oficial.

## Cómo trabajar en este repo

- Antes de cerrar una tarea: `./gradlew ktlintCheck detekt testDebugUnitTest`. Si cambia un flujo crítico, también `connectedDebugAndroidTest` en un emulador (`docs/fase-8.md`).
- Una rama y un PR por tarea, con commits chicos.
- No agregar dependencias pagas ni APIs con clave facturable.
- Ante una duda de alcance, revisar el PDF en `docs/` antes de inventar.
