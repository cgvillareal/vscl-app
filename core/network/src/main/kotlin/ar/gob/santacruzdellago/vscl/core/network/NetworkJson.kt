package ar.gob.santacruzdellago.vscl.core.network

import kotlinx.serialization.json.Json

/** Configuración única de kotlinx.serialization: tolera campos nuevos del JSON publicado. */
val NetworkJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}
