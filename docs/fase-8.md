# Fase 8 · Calidad y publicación

Estado al 2026-12-15: R8 verificado, Baseline Profile, íconos, firma, borrado de datos, política de privacidad y
textos de Play. Falta lo que pide cuentas o decisiones de la municipalidad (ver **Pendiente**).

## R8

El release ya se minificaba desde la Fase 0 (`isMinifyEnabled`, `isShrinkResources`). Se probó el APK minificado
en un emulador API 37 con los datos reales del scraper: inicio con avisos, clima y feriados, turismo con fotos,
ficha (ruta con argumento), mapa de osmdroid con pines, digesto con 483 ordenanzas y búsqueda de texto completo, y
servicios. No hizo falta ninguna regla propia: kotlinx.serialization, Ktor, Room, Koin y Navigation traen las
suyas. **No se probaron con R8** los reclamos contra Supabase ni los avisos (falta configurar Supabase y Firebase):
probarlos en el primer build firmado, antes de la prueba cerrada.

## Baseline Profile

`:baselineprofile` recorre la app del vecino (inicio, turismo, digesto, reclamos, más, con scroll en las listas)
y guarda el perfil en `app/src/release/generated/baselineProfiles/`, que se versiona. `profileinstaller` lo
aplica en los teléfonos que no lo reciben de Play.

Regenerarlo cuando cambien mucho las pantallas (necesita un emulador o teléfono con Android 13 o más):

```bash
# Con los datos publicados en GitHub Pages:
./gradlew :app:generateBaselineProfile

# Mientras Pages no esté publicado, con el JSON del scraper servido en la computadora:
./gradlew :tools:scraper:run --args="--out build/site --services tools/scraper/data/services.json"
(cd build/site && python3 -m http.server 8080) &
adb reverse tcp:8080 tcp:8080
./gradlew :app:generateBaselineProfile -Pvscl.dataBaseUrl=http://localhost:8080/
```

`-Pvscl.dataBaseUrl` solo afecta a los builds de benchmark (`nonMinifiedRelease`, `benchmarkRelease`), que además
permiten HTTP sin cifrar a `localhost`. El release publicado no cambia.

Arranque en frío en el emulador (mediana de 10): 1137 ms sin compilar y 1071 ms con el perfil. En el emulador la
diferencia es chica; medirlo en un teléfono de gama baja con
`./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest` (en emulador agregar
`-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR`).

## Tests de UI en dispositivo

Flujos críticos sobre la app real (pantallas, ViewModels, repositorios, Room y WorkManager). Solo se simula lo
que sale del teléfono:
- **Internet:** `FakeBackend` (`core:testing`) reemplaza el `HttpClientEngine` de Koin y responde como Supabase y
  GitHub Pages. Guarda estado (lo que se envía aparece después en el seguimiento) y registra cada llamada.
- **GPS:** un proveedor fijo en la plaza central.
- **Permisos:** se dan de antemano (`GrantPermissionRule`), sin diálogos del sistema.

Lo carga un runner propio (`VsclTestRunner`, `GestionTestRunner`) justo después de `startKoin`. Cada test empieza
sin reclamos, sin sesión y sin trabajos pendientes. También corre el chequeo de accesibilidad, y si un test falla
queda una captura en `build/outputs/connected_android_test_additional_output/`.

| Test | Flujo |
|---|---|
| `ClaimFlowsTest.reclamoCompletoSeEnviaYSeSigue` | 3 pasos → cola → WorkManager lo envía → seguimiento con código y área → la lista |
| `ClaimFlowsTest.sinConexionQuedaEnLaColaHastaQueVuelva` | Sin red: queda “Pendiente de envío” |
| `ClaimFlowsTest.rechazadoPorElTopeDiarioSePuedeDescartar` | `DAILY_LIMIT` del servidor → reintentar o descartar |
| `ClaimFlowsTest.severidadAltaAvisaDeEmergenciaYPideFoto` | Aviso de 911/Bomberos y foto obligatoria |
| `ClaimFlowsTest.ruidosNoOfreceSeveridadAlta` | Severidades permitidas por tipo |
| `ResolvedAndPrivacyFlowsTest.calificaUnReclamoResuelto` | 4 estrellas con comentario → `rate_claim` |
| `ResolvedAndPrivacyFlowsTest.borraSusDatosYLaListaQuedaVacia` | Más → Tus datos → borrar → `delete_my_data` |
| `GestionFlowsTest.loginConContrasenaIncorrecta` | Mensaje de credenciales inválidas |
| `GestionFlowsTest.bandejaPorSeveridadConfirmarYTomar` | Alta antes que Media → confirmar Alta → Tomar → En curso |

```bash
./gradlew :app:connectedDebugAndroidTest :app-gestion:connectedDebugAndroidTest
```

En CI corren en el job `ui-tests` (emulador API 35). Las reglas de rol, transiciones y RLS no se prueban acá: son
de los tests pgTAP y del dominio.

Encontraron un error real: al centrar el mapa en el GPS, el redondeo de osmdroid al redimensionarse el mapa se
tomaba como “ubicación ajustada a mano”, y se perdía la precisión del GPS. Ya está corregido en `PinMoveFilter`.

## Firma

Play App Signing: Google guarda la clave de la app y nosotros firmamos con una **clave de subida**. Crearla una
vez y guardarla fuera del repo (y con copia de seguridad):

```bash
keytool -genkeypair -v -keystore ~/claves/vscl-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 9125
```

En `local.properties`:

```properties
release.storeFile=/home/…/claves/vscl-upload.jks
release.storePassword=…
release.keyAlias=upload
release.keyPassword=…
```

En CI, las mismas como secretos `VSCL_RELEASE_STORE_FILE`, `VSCL_RELEASE_STORE_PASSWORD`,
`VSCL_RELEASE_KEY_ALIAS` y `VSCL_RELEASE_KEY_PASSWORD`. Sin clave, el release sale sin firmar (alcanza para R8 y
los tests). Para Play: `./gradlew :app:bundleRelease :app-gestion:bundleRelease`. Antes de cada versión, subir
`versionCode` y `versionName` en `app/build.gradle.kts` y `app-gestion/build.gradle.kts`.

## Privacidad

- **Borrar mis datos** (Más → Tus datos y cómo borrarlos): RPC `delete_my_data` y limpieza del teléfono. Criterio
  adoptado, **a validar con la municipalidad**: se borran la cuenta anónima, el contacto y los comentarios, los
  reclamos seguidos y los tokens; el reclamo queda como registro municipal con un `citizen_id` al azar. Las fotos
  quedan en la carpeta del uuid de la cuenta borrada (moverlas pide la API de Storage).
- **Sin respaldo**: `allowBackup="false"` y reglas explícitas (`data_extraction_rules.xml`, `backup_rules.xml`).
- **Política**: `docs/site/privacidad.html`. El workflow `scrape.yml` la publica en Pages con el JSON:
  `https://cgvillareal.github.io/vscl-app/privacidad.html`. Completar lo marcado “A confirmar” antes de publicar.
- **Seguridad de los datos (Play)**: respuestas en `docs/play/seguridad-de-los-datos.md`.

## Play Store

- Fichas: `docs/play/vecino/ficha.md` y `docs/play/gestion/ficha.md` (Gestión como app privada o prueba interna).
- Íconos de 512 px en `docs/play/*/icon-512.png`, generados con `tools/play-assets/icon.py`.
- Las cuentas personales de Play Console creadas desde noviembre de 2023 deben hacer una **prueba cerrada con al
  menos 12 testers durante 14 días** antes de producción. Con una cuenta de organización (la municipalidad) no
  hace falta. La meta del plan es crash-free ≥ 99 % en esa prueba (Play Console → Android vitals).

## Pendiente

- Decidir la cuenta de Play (municipalidad u organización comunitaria) y el uso de la marca.
- Completar la política (responsable, contacto, región de Supabase, plazo de conservación) y validar el criterio de
  borrado.
- Configurar Supabase y Firebase en un build firmado y probar reclamos y avisos con R8.
- Ver correr el job `ui-tests` en GitHub Actions (localmente pasan en API 37; CI usa API 35).
- Capturas y gráfico de funciones de Play.
- Correr los tests pgTAP (incluido `07_delete_my_data`) con `supabase start && supabase test db`.
- Medir el arranque en un teléfono real.
