# Fase 0 · Preparación

Fecha: 2026-12-14.

## Hecho

- **Módulos** (`settings.gradle.kts`): `app`, `app-gestion`, 9 módulos `core:*`, 6 features del vecino con `data · domain · presentation`, `feature:claims`, `feature:claims-admin` y `tools:scraper`.
  `feature:claims` y `feature:claims-admin` son solo de presentación: su dominio y sus datos viven en `core:claims`, que comparten las dos apps.
- **Convention plugins** (`build-logic/convention`):

  | Plugin | Uso |
  |---|---|
  | `vscl.android.application` | app con R8 en release y sufijo `.debug` |
  | `vscl.android.application.compose` | lo anterior más Compose |
  | `vscl.android.library` | librería Android con namespace derivado del path |
  | `vscl.android.library.compose` | librería con Compose y Robolectric para Compose UI Test |
  | `vscl.android.feature` | capa `presentation`: Compose, ViewModel, Navigation, Koin y `core:testing` |
  | `vscl.jvm.library` | Kotlin puro (`domain`, `scraper`) |

  Todos aplican ktlint, detekt, Kover y Android Lint. Los módulos `domain` y `presentation` exigen Kover ≥ 80 %.
- **Catálogo** (`gradle/libs.versions.toml`): última estable de cada artefacto al 2026-12-14.
- **CI** (`.github/workflows/ci.yml`): ktlint, detekt, Lint, tests unitarios, Kover y APK debug de las dos apps como artefacto.
- **Código mínimo**: tema M3 en `core:designsystem` (azul lago y verde sierras; pizarra `#24394A` para Gestión), `MainDispatcherRule` en `core:testing`, y las dos apps con Koin iniciado y una pantalla provisoria.

## Verificaciones del sitio

- `GET https://santacruzdellago.gob.ar/wp-json/wp/v2/posts` **responde 200 con JSON**. Por ejemplo, el post 1011 “Arreglo de luminarias en Av. Los Olmos”. Los avisos de la Fase 2 pueden salir de la WordPress REST API.
- **Coordenadas de la localidad** (Nominatim, nodo OSM 5576303452): lat **-31.3702739**, lon **-64.5175231**. Bounding box: lat -31.3903 a -31.3503 y lon -64.5375 a -64.4975.

## Decisiones técnicas

- **AGP 9 con Kotlin integrado**: no se aplica `org.jetbrains.kotlin.android`. El KGP 2.5.0 del catálogo entra al classpath desde el `build.gradle.kts` raíz.
- **compileSdk 37.1** (`compileSdkMinor = 1`): lo exige Compose 1.13 (BOM 2026.12.00). targetSdk 37 y minSdk 26.
- **El daemon de Gradle usa JDK 21** (`gradle/gradle-daemon-jvm.properties`). detekt 1.23.8, la última estable, falla con JDK 25. Además, su configuración `detekt` queda fijada en Kotlin 2.0.21 para que el KGP del proyecto no la alinee. Cuando salga detekt 2.0 estable, conviene migrar y quitar los dos ajustes.
- **Lint**: los avisos de versiones nuevas están desactivados (`config/lint/lint.xml`). Las versiones se suben a mano, en un PR propio.

## Pendiente

- Reglas de detekt específicas de Compose (`io.nlopez.compose.rules`): evaluarlas junto con la migración a detekt 2.
- `supabase/` se crea en la Fase 5.
