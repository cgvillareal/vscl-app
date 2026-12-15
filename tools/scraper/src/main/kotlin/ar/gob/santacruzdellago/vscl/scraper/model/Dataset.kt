package ar.gob.santacruzdellago.vscl.scraper.model

import kotlinx.serialization.Serializable

/** Envoltorio de cada archivo publicado: `{ "version": "2026-12-14", "items": [...] }`. */
@Serializable
data class Dataset<T>(val version: String, val items: List<T>)

/** `meta.json`: versión, fecha y cantidad de ítems por archivo (la usa el control de caída). */
@Serializable
data class Meta(
    val schemaVersion: Int = SCHEMA_VERSION,
    val version: String,
    val generatedAt: String,
    val counts: Map<String, Int>,
) {
    companion object {
        const val SCHEMA_VERSION = 1
    }
}
