package ar.gob.santacruzdellago.vscl.core.claims.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Respuesta de error de Supabase. Las RPC señalan los rechazos de negocio con SQLSTATE P0001 y un
 * mensaje estable (`DAILY_LIMIT`, `PHOTO_REQUIRED`…); Storage informa los duplicados con 409.
 */
class SupabaseException(val status: Int, val code: String?, override val message: String) : Exception(message) {

    val isBusinessRule: Boolean get() = code == "P0001"
    val isDuplicate: Boolean get() = status == CONFLICT || code == CONFLICT.toString() || "already exists" in message
    val isServerError: Boolean get() = status >= SERVER_ERROR
    val isNotSignedIn: Boolean get() = code == NOT_SIGNED_IN
    val isInvalidCredentials: Boolean get() = status == BAD_REQUEST && code == "invalid_credentials"

    companion object {
        /** Sin sesión del personal: la app vuelve al login. */
        const val NOT_SIGNED_IN = "NOT_SIGNED_IN"
        private const val BAD_REQUEST = 400
        private const val UNAUTHORIZED = 401
        private const val CONFLICT = 409
        private const val SERVER_ERROR = 500
        private val json = Json { ignoreUnknownKeys = true }

        fun notSignedIn() = SupabaseException(UNAUTHORIZED, NOT_SIGNED_IN, "Sin sesión")

        fun parse(status: Int, body: String): SupabaseException {
            val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            fun field(vararg names: String) = names.firstNotNullOfOrNull { obj?.text(it) }
            return SupabaseException(
                status = status,
                code = field("code", "statusCode", "error_code"),
                message = field("message", "msg", "error_description", "error") ?: "HTTP $status",
            )
        }

        private fun JsonObject.text(name: String): String? = runCatching {
            get(name)?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }
}
