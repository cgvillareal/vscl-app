# Fase 2 · Inicio, servicios y avisos

Fecha: 2026-12-14.

## Qué hay

| Módulo | Contenido |
|---|---|
| `feature:home` | Saludo según la hora, clima actual (Open-Meteo), próximo feriado (ArgentinaDatos) y accesos rápidos: Pagos, Reclamos, Guardia Urbana, Ambulancia, Registro Civil y Licencias |
| `feature:news` | Avisos municipales: lista, detalle y PDF adjunto en Custom Tabs. Inicio muestra los dos primeros |
| `feature:services` | Servicios y contacto por categoría (emergencias, pagos, municipalidad) con Llamar, WhatsApp, Abrir y Cómo llegar |
| `app` | Barra inferior (Inicio, Turismo, Reclamos, Digesto, Más) y conexión entre features |
| `core:database` | Versión 2 (auto-migración): `services`, `notices`, `weather` y `holidays` |
| `core:designsystem` | `ExternalActions`: marcador, WhatsApp, mapa y Custom Tabs |

Turismo, Reclamos y Digesto muestran “Próximamente” hasta las fases 3, 5 y 4.

## Fuentes (todas gratuitas y sin clave)

| Dato | Fuente | Caché |
|---|---|---|
| Servicios | `services.json` en GitHub Pages (curado a mano) | Room + ETag |
| Avisos | `notices.json` en GitHub Pages, generado por el scraper desde la portada | Room + ETag |
| Clima | `api.open-meteo.com/v1/forecast` con las coordenadas de la localidad | Último valor en Room |
| Feriados | `api.argentinadatos.com/v1/feriados/{año}` | Room; se descarga una vez por año (el actual y el siguiente) |

**Avisos:** la WP REST API del sitio responde, pero `/wp/v2/posts` tiene solo 4 entradas de prueba (Lorem Ipsum). Los avisos reales están maquetados con Elementor en la portada, así que el scraper los lee de ahí (`NoticeParser`). El sitio no publica la fecha: se aproxima con la carpeta del PDF (`/uploads/2026/06/` → “junio 2026”).

## Decisiones

- **Inicio no depende de otros features.** Los avisos llegan como slot (`noticesSection`) y los accesos rápidos son un enum que la app traduce a `ServicesDestination(focusId)`. La pantalla de servicios hace scroll hasta la ficha pedida.
- **Teléfonos pendientes.** Guardia Urbana, Ambulancia, Registro Civil, Licencias y Dispensario figuran con `pending: true` en `services.json`: la ficha aparece sin botones hasta que la municipalidad confirme los números.
- **Pagos.** El botón abre `municipalidad.com/vscl` en Custom Tabs. No hay pasarela propia.
- **Sin red.** Cada pantalla muestra lo guardado y el aviso no bloqueante `StaleDataNotice` con Reintentar. El clima sin datos guardados no muestra nada: no se inventa.
- **KSP incremental desactivado** (`ksp.incremental=false`): con Gradle 9.9 falla de forma intermitente con “Number of loaded files in snapshots differs”.

## Cobertura (Kover, líneas)

| Módulo | domain | presentation |
|---|---|---|
| home | 87 % | 88 % |
| news | 100 % | 97 % |
| services | 100 % | 95 % |

## Pendiente

- Teléfonos de guardia urbana, ambulancia, registro civil, licencias y dispensario.
- Activar GitHub Pages (Source = GitHub Actions) para que la app tenga datos reales.
