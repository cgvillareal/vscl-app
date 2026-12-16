package ar.gob.santacruzdellago.vscl.core.claims.data.push

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.notifications.PushApp
import ar.gob.santacruzdellago.vscl.core.notifications.PushTokenProvider
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Alta y baja del token de FCM del teléfono en `device_tokens`. */
interface DeviceTokens {
    /** Registra el token si hay sesión y Firebase está configurado; si no, no hace nada. */
    suspend fun register()

    /** Da de baja el token (al cerrar sesión en Gestión). */
    suspend fun unregister()
}

class SupabaseDeviceTokens(
    private val api: SupabaseApi,
    private val config: SupabaseConfig,
    private val tokens: PushTokenProvider,
    private val app: PushApp,
) : DeviceTokens {

    override suspend fun register() {
        // Sin sesión no se registra: el vecino anónimo se crea recién al enviar su primer reclamo.
        if (!config.isConfigured || !api.hasSession()) return
        val token = tokens.current() ?: return
        api.rpcUnit(
            "register_device_token",
            buildJsonObject {
                put("p_token", token)
                put("p_app", app.name)
            },
        )
    }

    override suspend fun unregister() {
        if (!config.isConfigured || !api.hasSession()) return
        val token = tokens.current() ?: return
        api.rpcUnit("unregister_device_token", buildJsonObject { put("p_token", token) })
    }
}
