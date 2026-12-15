package ar.gob.santacruzdellago.vscl.core.notifications

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

/**
 * Datos públicos del proyecto de Firebase (los mismos que trae `google-services.json`). Cada app los
 * lee de `local.properties`; no son secretos, pero tampoco se versionan.
 */
data class FirebaseConfig(val projectId: String, val senderId: String, val apiKey: String, val appId: String) {
    val isConfigured: Boolean
        get() = listOf(projectId, senderId, apiKey, appId).all { it.isNotBlank() }

    internal fun toOptions(): FirebaseOptions = FirebaseOptions.Builder()
        .setProjectId(projectId)
        .setGcmSenderId(senderId)
        .setApiKey(apiKey)
        .setApplicationId(appId)
        .build()
}

object FirebaseSetup {
    /** Inicializa Firebase una sola vez. Sin configuración devuelve false y la app sigue sin avisos. */
    fun initialize(context: Context, config: FirebaseConfig): Boolean {
        if (!config.isConfigured) return false
        if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context, config.toOptions())
        return true
    }
}
