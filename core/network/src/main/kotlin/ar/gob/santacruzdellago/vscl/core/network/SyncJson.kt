package ar.gob.santacruzdellago.vscl.core.network

import kotlinx.serialization.DeserializationStrategy

/**
 * Descarga condicional + guardado: si el servidor responde 304 no se toca nada;
 * si hay datos nuevos se llama a [store] (que escribe en Room y guarda el ETag).
 */
suspend fun <T> ConditionalJsonFetcher.sync(
    path: String,
    etag: String?,
    deserializer: DeserializationStrategy<T>,
    store: suspend (body: T, etag: String?) -> Unit,
): Result<Unit> = fetch(path, etag, deserializer).fold(
    onSuccess = { response ->
        safeRequest { if (response is ConditionalResponse.Modified) store(response.body, response.etag) }
    },
    onFailure = { Result.failure(it) },
)
