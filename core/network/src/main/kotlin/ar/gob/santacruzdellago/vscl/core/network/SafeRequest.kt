package ar.gob.santacruzdellago.vscl.core.network

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

/**
 * Ejecuta una llamada de red y traduce sus excepciones a [AppError].
 * La cancelación de la corrutina se relanza siempre.
 */
@Suppress("TooGenericExceptionCaught") // es justamente el borde donde se normalizan los errores
suspend fun <T> safeRequest(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e.toAppError())
}

internal fun Throwable.toAppError(): AppError = when (this) {
    is AppError -> this

    is HttpRequestTimeoutException -> AppError.Network(this)

    is ResponseException -> when (response.status) {
        HttpStatusCode.NotFound -> AppError.NotFound(message)
        else -> AppError.Unknown(this)
    }

    is IOException -> AppError.Network(this)

    is SerializationException -> AppError.Unknown(this)

    else -> AppError.Unknown(this)
}
