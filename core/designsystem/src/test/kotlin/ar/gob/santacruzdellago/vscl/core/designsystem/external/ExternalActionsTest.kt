package ar.gob.santacruzdellago.vscl.core.designsystem.external

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ExternalActionsTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val actions = ExternalActions(app)

    private fun lastIntent(): Intent = shadowOf(app).nextStartedActivity

    @Test
    fun `llamar abre el marcador sin pedir permiso`() {
        actions.call("+543541684159")
        val intent = lastIntent()
        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals("tel:+543541684159", intent.dataString)
    }

    @Test
    fun `whatsapp usa wa me con solo digitos`() {
        actions.whatsapp("+5493541684159")
        assertEquals("https://wa.me/5493541684159", lastIntent().dataString)
    }

    @Test
    fun `abrir mapa y web`() {
        actions.openMap("https://maps.app.goo.gl/RrRVw5GUFs6EFEcu7")
        assertEquals("https://maps.app.goo.gl/RrRVw5GUFs6EFEcu7", lastIntent().dataString)
        actions.openWeb("https://www.municipalidad.com/vscl/home/menu")
        assertEquals("https://www.municipalidad.com/vscl/home/menu", lastIntent().dataString)
    }

    @Test
    fun `ubicacion con geo uri y correo`() {
        actions.openLocation(-31.3684542, -64.5157734, "Rosas del Lago")
        assertEquals(
            "geo:-31.3684542,-64.5157734?q=-31.3684542,-64.5157734(Rosas%20del%20Lago)",
            lastIntent().dataString,
        )
        actions.email("info@example.org")
        val intent = lastIntent()
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto:info@example.org", intent.dataString)
    }
}
