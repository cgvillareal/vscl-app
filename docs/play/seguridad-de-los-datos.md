# Formulario de seguridad de los datos (Play Console)

Respuestas a partir del código (Fase 8). Revisarlas si cambia lo que la app guarda o envía.

## Preguntas generales (las dos apps)

| Pregunta | Respuesta |
|---|---|
| ¿Recopila o comparte datos del usuario? | Sí |
| ¿Los datos se encriptan en tránsito? | Sí (HTTPS en todas las conexiones) |
| ¿Se puede pedir que se borren los datos? | Sí. Vecino: desde la app (Más → Tus datos). Gestión: lo hace la administración. |
| Compartir con terceros | No. Supabase, Firebase y OpenStreetMap actúan como proveedores de servicio, que Play no cuenta como “compartir”. |

## VSCL (vecinos)

| Tipo de dato (Play) | Recopilado | Opcional | Para qué (categoría de Play) |
|---|---|---|---|
| Ubicación precisa | Sí | Sí (se puede marcar el punto a mano) | Funcionalidad de la app |
| Fotos | Sí | Sí, salvo severidad Alta | Funcionalidad de la app |
| Otro contenido generado por el usuario (descripción, referencia, calificación y comentario) | Sí | La descripción no | Funcionalidad de la app |
| Número de teléfono / e-mail (contacto) | Sí | Sí | Funcionalidad de la app (comunicación del municipio) |
| ID de usuario (cuenta anónima) | Sí | No | Funcionalidad de la app, prevención de abuso (tope diario) |
| ID del dispositivo u otros (token de avisos) | Sí | Sí (permiso de notificaciones) | Funcionalidad de la app |

Ninguno se usa para publicidad, analítica ni personalización. Se procesan en el servidor (no son efímeros).

## VSCL Gestión

| Tipo de dato | Recopilado | Opcional | Para qué |
|---|---|---|---|
| Nombre | Sí | No | Funcionalidad de la app, administración de la cuenta |
| Dirección de correo | Sí | No | Administración de la cuenta |
| Fotos (zona asegurada, cierre) | Sí | Sí | Funcionalidad de la app |
| Otro contenido generado (notas, motivos) | Sí | Sí | Funcionalidad de la app |
| ID del dispositivo u otros (token de avisos) | Sí | Sí | Funcionalidad de la app |
| Ubicación | No (el mapa muestra reclamos, no la ubicación del agente) | — | — |
