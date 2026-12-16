package ar.gob.santacruzdellago.vscl.core.designsystem.external

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri

/**
 * Acciones que salen de la app. Viven en la UI (necesitan `Context`); el ViewModel nunca las conoce.
 * - Llamar abre el marcador (ACTION_DIAL): no hace falta el permiso CALL_PHONE.
 * - Las webs (pagos, PDFs) se abren en Custom Tabs.
 */
class ExternalActions(private val context: Context) {

    fun call(phone: String) = start(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))

    /** [e164] con o sin “+”: `+5493541684159`. */
    fun whatsapp(e164: String) = view("https://wa.me/${e164.filter(Char::isDigit)}")

    fun openMap(url: String) = view(url)

    /** Punto en la app de mapas que tenga el vecino (geo URI, sin depender de Google Maps). */
    fun openLocation(latitude: Double, longitude: Double, label: String) =
        view("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})")

    fun email(address: String) = start(Intent(Intent.ACTION_SENDTO, "mailto:$address".toUri()))

    fun openWeb(url: String) {
        try {
            CustomTabsIntent.Builder().setShowTitle(true).build().apply {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }.launchUrl(context, url.toUri())
        } catch (_: ActivityNotFoundException) {
            view(url)
        }
    }

    private fun view(url: String) = start(Intent(Intent.ACTION_VIEW, url.toUri()))

    private fun start(intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // Sin app para manejarlo (ej.: tablet sin marcador): no hay nada que hacer.
        }
    }
}

@Composable
fun rememberExternalActions(): ExternalActions {
    val context = LocalContext.current
    return remember(context) { ExternalActions(context) }
}
