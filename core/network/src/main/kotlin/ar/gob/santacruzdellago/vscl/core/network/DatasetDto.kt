package ar.gob.santacruzdellago.vscl.core.network

import kotlinx.serialization.Serializable

/** Envoltorio de los JSON publicados por `tools/scraper`: `{ "version": "…", "items": [...] }`. */
@Serializable
data class DatasetDto<T>(val version: String, val items: List<T>)
