package ar.gob.santacruzdellago.vscl.core.common.error

/**
 * Errores tipados de la app. Viajan como causa de un `Result.failure` desde los repositorios
 * hasta el ViewModel, que los convierte en texto con [toUiText].
 */
sealed class AppError(message: String? = null, cause: Throwable? = null) : Exception(message, cause) {

    /** Sin conexión, timeout o servidor inalcanzable. */
    class Network(cause: Throwable? = null) : AppError("Error de red", cause)

    /** El recurso pedido no existe (HTTP 404 o id desconocido). */
    class NotFound(message: String? = null) : AppError(message ?: "No encontrado")

    /** Cualquier otro error, incluidas respuestas mal formadas. */
    class Unknown(cause: Throwable? = null) : AppError(cause?.message ?: "Error desconocido", cause)
}

/** Normaliza cualquier excepción a un [AppError]. */
fun Throwable.asAppError(): AppError = this as? AppError ?: AppError.Unknown(this)
