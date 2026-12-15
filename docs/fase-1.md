# Fase 1 · Core y pipeline de datos

Fecha: 2026-12-14.

## Core

| Módulo | Contenido |
|---|---|
| `core:common` | `DispatcherProvider`, `AppError` (Network, NotFound, Unknown), `UiText` y `Throwable.toUiText()` |
| `core:network` | `HttpClientFactory` (Ktor + OkHttp, User-Agent propio), `safeRequest`, `ConditionalJsonFetcher` (ETag / 304) |
| `core:database` | `VsclDatabase` (Room + KSP), tabla `sync_metadata` con el ETag y la versión de cada JSON |
| `core:designsystem` | `VsclAsyncImage` con placeholder de sierras, `VsclImageLoader` (caché en disco), `SeverityBadge`, `StaleDataNotice`, `EmptyState` y `LoadingState` |
| `core:testing` | `MainDispatcherRule` y `TestDispatcherProvider` |

`AppError` vive en `core:common` y no en `core:network`, para que `presentation` lo convierta en texto sin depender de la capa de red. Los repositorios lo propagan como causa de `Result.failure`, que es lo que propone el código de referencia del PDF.

## Pipeline (`tools/scraper`)

`./gradlew :tools:scraper:run --args="--out build/site --services tools/scraper/data/services.json"`

El workflow `.github/workflows/scrape.yml` lo corre a diario y publica en `https://cgvillareal.github.io/vscl-app/`. **Hay que activar Pages con Source = GitHub Actions** en la configuración del repo.

Archivos generados: `accommodations.json` (26), `gastronomy.json` (14), `ordinances.json` (483 tras deduplicar), `services.json` y `meta.json`.

### Las 12 fallas del relevamiento

| # | Falla | Tratamiento |
|---|---|---|
| 1 | Menú con hosts inválidos | `services.json` curado a mano |
| 2 | WhatsApp sin código de país | `Phones.whatsapp` → `+549…` |
| 3 | `wa.me/` vacío | `whatsapp = null` y `EMPTY_WHATSAPP` |
| 4 | Redes repetidas entre fichas | `SHARED_SOCIAL_LINK` en las dos fichas |
| 5 | ORD 238-2019 ×7 y 221-2019 ×2 | dedupe por (número, sufijo, año, URL) |
| 6 | Año mal rotulado (470, 145) | año de la sección, `labeledYear` y `YEAR_MISMATCH` |
| 7 | Ordenanzas con el mismo archivo | `SHARED_FILE` |
| 8 | Sin búsqueda en el digesto | Room FTS en la Fase 4 |
| 9 | Slugs inestables | parseo por contenido y `PageLocator` con fallback a `/wp-json/wp/v2/pages` |
| 10 | Accesos de portada sin enlace | `services.json` |
| 11 | Avisos sin fecha | WP REST, verificada en la Fase 0 (Fase 2) |
| 12 | Imagen “no disponible” y mayúsculas | `imageUrl = null` + `MISSING_IMAGE`, Title Case |

### Hallazgos nuevos (2026-12-14)

- **El digesto ya tiene sección 2018** (37 ítems). El PDF la daba por faltante.
- **Enlaces rotos**: ORD 192-2018 BIS y ORD 184-2018 tienen el título pegado como URL (`http://ORD%20192-2018…`). Quedan con `url = null` y `BROKEN_LINK`. Conviene sumarlas al reporte para la municipalidad.
- ORD 194-2018 y 205-2018 comparten archivo de Drive.

## Pendiente

- Teléfonos de Guardia Urbana, ambulancia, Registro Civil, licencias y dispensario (`services.json`, `pending: true`).
- `lat` y `lng` de las fichas: se resuelven en la Fase 3 a partir de los enlaces cortos de Maps o de Georef/Nominatim.
