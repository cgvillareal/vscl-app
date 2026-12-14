package ar.gob.santacruzdellago.vscl.core.network

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.DeserializationStrategy

/** Respuesta de una descarga condicional con ETag. */
sealed interface ConditionalResponse<out T> {
    /** El servidor respondió 304: lo guardado sigue vigente. */
    data object NotModified : ConditionalResponse<Nothing>

    data class Modified<T>(val body: T, val etag: String?) : ConditionalResponse<T>
}

/**
 * Descarga JSON con `If-None-Match`, para no reprocesar los archivos de GitHub Pages
 * cuando no cambiaron. El ETag se guarda en Room (`core:database`).
 */
class ConditionalJsonFetcher(private val client: HttpClient, private val config: NetworkConfig) {
    suspend fun <T> fetch(
        path: String,
        etag: String?,
        deserializer: DeserializationStrategy<T>,
    ): Result<ConditionalResponse<T>> = safeRequest {
        val response = client.get(config.dataBaseUrl + path) {
            // Ktor trataría el 304 como una redirección sin resolver: el estado se revisa a mano.
            expectSuccess = false
            if (etag != null) header(HttpHeaders.IfNoneMatch, etag)
        }
        when {
            response.status == HttpStatusCode.NotModified -> ConditionalResponse.NotModified

            response.status == HttpStatusCode.NotFound -> throw AppError.NotFound(path)

            !response.status.isSuccess() -> throw AppError.Unknown(
                IllegalStateException("HTTP ${response.status.value} al descargar $path"),
            )

            else -> ConditionalResponse.Modified(
                body = NetworkJson.decodeFromString(deserializer, response.bodyAsText()),
                etag = response.headers[HttpHeaders.ETag],
            )
        }
    }
}
