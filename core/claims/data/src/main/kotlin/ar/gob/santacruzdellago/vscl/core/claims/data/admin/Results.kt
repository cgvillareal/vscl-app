package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseException
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionError
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionRejected
import kotlin.coroutines.cancellation.CancellationException

/**
 * Como runCatching, pero deja pasar la cancelación y convierte los rechazos de negocio del
 * servidor (P0001 con un código estable) en [ActionRejected].
 */
internal inline fun <T> runCatchingSupabase(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: SupabaseException) {
    Result.failure(if (e.isBusinessRule) ActionRejected(ActionError.of(e.message)) else e)
} catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
    Result.failure(e)
}
