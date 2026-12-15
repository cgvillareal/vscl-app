# Fase 3 · Turismo y mapa

Fecha: 2026-12-14.

## Qué hay

| Módulo | Contenido |
|---|---|
| `feature:tourism` | Búsqueda, pestañas Alojamiento 26 / Comida 14 y chip Mapa (como el boceto 2), filtro por rubro y ficha con foto, habilitación, WhatsApp, Llamar, Cómo llegar, “Ver en el mapa”, redes, web y correo |
| `feature:map` | Mapa OSM (osmdroid) con alojamientos y gastronomía, filtros por tipo y tarjeta con “Ver ficha” |
| `core:database` | Versión 3: tabla `listings`, compartida por turismo y mapa |
| `core:designsystem` | `ExternalActions.openLocation` (geo URI) y `email` |
| `tools/scraper` | Coordenadas de cada ficha (`MapsLocator`) |

Criterio de cierre del plan: “26 alojamientos y 14 locales visibles; acciones ocultas si falta el dato”. Se cumple: cada botón aparece solo si la ficha tiene el dato.

## Coordenadas sin geocodificar

El plan proponía geocodificar en el pipeline con Georef o Nominatim. El sitio no publica direcciones, solo enlaces cortos de Google Maps (`maps.app.goo.gl/…`), así que no hay nada que geocodificar. Esos enlaces redirigen a una URL que ya trae el punto del lugar (`!3d<lat>!4d<lng>`).

El scraper pide el enlace sin seguir la redirección y lee solo la cabecera `Location`: no descarga Google Maps ni usa ninguna API con clave. Hace una consulta por ficha y por día, con una pausa de medio segundo entre consultas.

Las coordenadas fuera de la zona de la localidad se descartan. Si una ficha tiene enlace pero no se pudo resolver, se marca con `UNRESOLVED_LOCATION`.

Resultado contra el sitio real: 30 de 30 enlaces resueltos, que son 16 alojamientos y los 14 locales. Los otros 10 alojamientos no tienen enlace de mapa en el sitio, así que no aparecen en el mapa. La ficha y la lista igual los muestran.

## Decisiones

- **Rubros como filtro.** En el sitio son texto libre (“Parrilla”, “Parrilla restaurante”). Se ofrecen los que agrupan al menos dos locales y se comparan por contenido. La búsqueda no distingue mayúsculas ni tildes.
- **Cómo llegar.** Usa el enlace publicado. Si no hay enlace pero sí coordenadas, abre un `geo:` en la app de mapas del vecino.
- **Redes compartidas.** Lo del Chavo usa el Facebook de El Faro de Carpier. La ficha lo avisa con texto: “puede no corresponder a este lugar”.
- **El mapa no depende de turismo.** Lee la tabla `listings` de core. Los datos los descarga Turismo; si el mapa se abre sin datos, explica cómo cargarlos.
- **Tiles de OSM.** User-Agent con el id de la app, caché en `cacheDir` y atribución “© colaboradores de OpenStreetMap” siempre visible.
- **El tipo no depende solo del color.** Los marcadores usan azul lago para alojamiento y verde sierras para gastronomía, y la tarjeta y los filtros dicen el tipo con texto.
- **`GeoPoint` en cada dominio.** `core:common` es una librería Android y los `domain` son Kotlin puro, así que turismo y mapa definen el suyo.

## Cobertura (Kover, líneas)

| Módulo | domain | presentation |
|---|---|---|
| tourism | 97 % | 91 % |
| map | — (solo modelos) | 97 % |

## Pendiente

- Coordenadas a mano para los 10 alojamientos sin enlace, si la municipalidad las aporta.
- Puntos de interés (municipalidad, dispensario, playas) y reclamos propios en el mapa (Fase 5).
