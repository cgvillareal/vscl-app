package ar.gob.santacruzdellago.vscl.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Test

class PushTextTest {
    private fun event(kind: String, status: String? = null, severity: String? = "MEDIA") =
        PushMessage.ClaimEvent("c-1", "R-1", "Bache", PushChannel.MIS_RECLAMOS, severity, kind, status)

    private fun alert(kind: String) = PushMessage.StaffAlert("c-1", "R-1", "Bache", PushChannel.GESTION, "ALTA", kind)

    @Test
    fun `el vecino ve tipo y código en el título y qué pasó en el cuerpo`() {
        val text = event("STATUS", "RESUELTO").text(PushApp.VECINO)
        assertEquals(R.string.push_claim_title, text.title)
        assertEquals(listOf("Bache", "R-1"), text.titleArgs)
        assertEquals(R.string.push_status_resolved, text.body)
    }

    @Test
    fun `cada cambio tiene su texto`() {
        assertEquals(R.string.push_status_on_hold, event("STATUS", "EN_ESPERA").text(PushApp.VECINO).body)
        assertEquals(R.string.push_status_rejected, event("STATUS", "RECHAZADO").text(PushApp.VECINO).body)
        assertEquals(R.string.push_status_updated, event("STATUS", null).text(PushApp.VECINO).body)
        assertEquals(
            R.string.push_severity_changed_high,
            event("SEVERITY", severity = "ALTA").text(PushApp.VECINO).body,
        )
        assertEquals(R.string.push_severity_changed_low, event("SEVERITY", severity = "BAJA").text(PushApp.VECINO).body)
        assertEquals(R.string.push_mitigated, event("MITIGATED").text(PushApp.VECINO).body)
        assertEquals(R.string.push_note, event("NOTE").text(PushApp.VECINO).body)
    }

    @Test
    fun `gestión ve el reclamo nuevo con la severidad en texto`() {
        val text = event("STATUS", "ASIGNADO", severity = "ALTA").text(PushApp.GESTION)
        assertEquals(R.string.push_new_claim_title, text.title)
        assertEquals(listOf("Bache", ResArg(R.string.push_severity_high)), text.bodyArgs)
    }

    @Test
    fun `alertas de plazos`() {
        assertEquals(R.string.push_alert_overdue_title, alert("OVERDUE").text(PushApp.GESTION).title)
        assertEquals(R.string.push_alert_escalated_body, alert("ESCALATED").text(PushApp.GESTION).body)
        assertEquals(R.string.push_alert_high_unanswered_title, alert("HIGH_UNANSWERED").text(PushApp.GESTION).title)
    }
}
