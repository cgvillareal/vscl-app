# Fase 4 · Digesto

Fecha: 2026-12-14.

## Qué hay

| Módulo | Contenido |
|---|---|
| `core:database` | Versión 4: tabla `ordinances` y su índice `ordinances_fts` (FTS4, tokenizer `unicode61`) |
| `feature:digest` | Buscador, chips de año con “Todos”, contador y fecha de actualización (boceto 3), PDF en Custom Tabs y marcador de inconsistencias |
| `app` | La pestaña Digesto queda activa; solo Reclamos sigue en “Próximamente” |

## Búsqueda

- **Por palabras:** “poda árboles” busca cada palabra como prefijo, y todas tienen que estar en el título. No distingue mayúsculas ni tildes, porque `unicode61` las ignora: “autorizacion” encuentra “AUTORIZACIÓN”, y al revés. Se descartan las palabras de una letra (“a”, “y”).
- **Por número:** “470”, “470-2026”, “ORD 470/2026” u “Ordenanza N° 470”. Si el texto incluye el año, ese año manda sobre el chip.
- **Seguridad:** el texto del vecino nunca llega crudo a `MATCH`. `DigestQuery.parse` lo reduce a palabras sin signos, y el repositorio arma `"poda*" "arboles*"` entre comillas, para que “or” o “not” no se lean como operadores.
- **Velocidad:** el criterio del plan es responder en menos de 200 ms sobre todo el digesto. Lo cubre un test con 2000 ordenanzas (hoy hay 483) sobre SQLite real en Robolectric.
- **Duplicados:** no hay. El scraper deduplica por (número, sufijo, año, URL) y la tabla usa el `id` como clave primaria.

## Inconsistencias (marcadas con texto, no solo con color)

| Advertencia del scraper | Qué ve el vecino |
|---|---|
| `YEAR_MISMATCH` (ORD 470 “2020” en 2026, ORD 145 “2026” en 2016) | “Año corregido: el título dice 2020, se publicó en esta sección.” |
| `SHARED_FILE` (ORD 194 y 205 de 2018) | “Otra ordenanza enlaza el mismo archivo: el PDF puede no ser el de esta.” |
| `BROKEN_LINK` (ORD 192-2018 BIS y 184-2018) | “Sin PDF” y “El sitio municipal no tiene un enlace válido…”; la fila no se puede tocar |

## Decisiones

- **Títulos en oración.** El sitio los publica en mayúsculas; se muestran en oración (“Autorización al D.E.M. a instalar…”) y las siglas con puntos quedan intactas. No se corrigen errores de tipeo del original (“DETLLADOS”).
- **Sin pausa al escribir.** Room FTS responde en milisegundos, así que cada tecla actualiza la lista con `flatMapLatest`, sin `debounce`.
- **Fecha de actualización.** Es la versión del JSON publicado (fecha del scraper), no la de la última descarga.
- **El PDF se abre en Custom Tabs**, como pide el plan. Son enlaces de Google Drive.

## Cobertura (Kover, líneas)

| Módulo | domain | presentation |
|---|---|---|
| digest | 91 % | 100 % |
