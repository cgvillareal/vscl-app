package ar.gob.santacruzdellago.vscl.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PushMessageTest {
    private val event = mapOf(
        "source" to "claim_events",
        "claim_id" to "c-1",
        "code" to "R-2026-000123",
        "type_name" to "Bache",
        "channel" to "MIS_RECLAMOS",
        "event_kind" to "STATUS",
        "status" to "EN_CURSO",
        "severity" to "MEDIA",
        "app" to "VECINO",
    )

    @Test
    fun `lee un evento del reclamo`() {
        assertEquals(
            PushMessage.ClaimEvent(
                "c-1",
                "R-2026-000123",
                "Bache",
                PushChannel.MIS_RECLAMOS,
                "MEDIA",
                "STATUS",
                "EN_CURSO",
            ),
            PushMessage.parse(event, PushApp.VECINO),
        )
    }

    @Test
    fun `lee una alerta de plazos`() {
        val alert = mapOf(
            "source" to "staff_alerts",
            "claim_id" to "c-1",
            "code" to "R-1",
            "type_name" to "Bache",
            "channel" to "URGENTES",
            "alert_kind" to "HIGH_UNANSWERED",
        )
        assertEquals(
            PushMessage.StaffAlert("c-1", "R-1", "Bache", PushChannel.URGENTES, null, "HIGH_UNANSWERED"),
            PushMessage.parse(alert, PushApp.GESTION),
        )
    }

    @Test
    fun `un canal que la app no tiene cae en el suyo`() {
        val message = PushMessage.parse(event + ("channel" to "GESTION"), PushApp.VECINO)
        assertEquals(PushChannel.MIS_RECLAMOS, message?.channel)
        assertEquals(PushChannel.MIS_RECLAMOS, PushMessage.parse(event - "channel", PushApp.VECINO)?.channel)
    }

    @Test
    fun `ignora mensajes ajenos o incompletos`() {
        assertNull(PushMessage.parse(mapOf("foo" to "bar"), PushApp.VECINO))
        assertNull(PushMessage.parse(event - "claim_id", PushApp.VECINO))
        assertNull(PushMessage.parse(event - "event_kind", PushApp.VECINO))
        assertNull(PushMessage.parse(event + ("source" to "otra"), PushApp.VECINO))
    }

    @Test
    fun `deep link por app`() {
        assertEquals("vscl://reclamos/c-1", PushApp.VECINO.claimDeepLink("c-1"))
        assertEquals("vscl-gestion://reclamos/c-1", PushApp.GESTION.claimDeepLink("c-1"))
    }
}
