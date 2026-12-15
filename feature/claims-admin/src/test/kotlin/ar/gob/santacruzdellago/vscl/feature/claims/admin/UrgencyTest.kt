package ar.gob.santacruzdellago.vscl.feature.claims.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionError
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionRejected
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.PhotoKind
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffRole
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.decimal
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.label
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.Span
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.Urgency
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.urgency
import java.time.Duration
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrgencyTest {
    private val hours = R.string.feature_claims_admin_hours
    private val days = R.string.feature_claims_admin_days

    @Test
    fun `lapsos en la unidad más grande`() {
        assertEquals(Span(R.string.feature_claims_admin_minutes, 1), Span.of(Duration.ZERO))
        assertEquals(Span(R.string.feature_claims_admin_minutes, 45), Span.of(Duration.ofMinutes(45)))
        assertEquals(Span(hours, 5), Span.of(Duration.ofMinutes(5 * 60 + 59)))
        assertEquals(Span(days, 2), Span.of(Duration.ofHours(50)))
    }

    @Test
    fun `primero la medida de los altos, después la respuesta, después el plazo`() {
        val alta = inboxClaim(severity = ClaimSeverity.ALTA, mitigationDueAt = NOW.plusSeconds(18 * 3_600))
        assertEquals(Urgency(R.string.feature_claims_admin_urgency_mitigate, Span(hours, 18)), alta.urgency(NOW))
        assertEquals(
            Urgency(R.string.feature_claims_admin_urgency_mitigate_overdue, isLate = true),
            alta.copy(mitigationDueAt = NOW.minusSeconds(1)).urgency(NOW),
        )
        val sinRespuesta = inboxClaim(firstResponseAt = null, firstResponseDueAt = NOW.plusSeconds(3_600))
        assertEquals(Urgency(R.string.feature_claims_admin_urgency_respond, Span(hours, 1)), sinRespuesta.urgency(NOW))
        assertEquals(
            Urgency(R.string.feature_claims_admin_urgency_respond_overdue, Span(hours, 2), isLate = true),
            sinRespuesta.copy(firstResponseDueAt = NOW.minusSeconds(7_200)).urgency(NOW),
        )
        assertEquals(Urgency(R.string.feature_claims_admin_urgency_due, Span(days, 3)), inboxClaim().urgency(NOW))
        assertEquals(
            Urgency(R.string.feature_claims_admin_urgency_overdue, Span(days, 2), isLate = true),
            inboxClaim(dueAt = NOW.minusSeconds(2 * 86_400L)).urgency(NOW),
        )
        assertEquals(
            Urgency(R.string.feature_claims_admin_urgency_paused),
            inboxClaim(status = ClaimStatus.EN_ESPERA).urgency(NOW),
        )
        assertEquals(Urgency(R.string.feature_claims_admin_urgency_none), inboxClaim(dueAt = null).urgency(NOW))
        assertEquals(
            Urgency(R.string.feature_claims_admin_status_resuelto),
            inboxClaim(status = ClaimStatus.RESUELTO).urgency(NOW),
        )
        assertEquals(
            Urgency(R.string.feature_claims_admin_status_rechazado),
            inboxClaim(status = ClaimStatus.RECHAZADO).urgency(NOW),
        )
    }

    @Test
    fun `cada estado, rol, acción, foto y error tiene su texto`() {
        assertEquals(ClaimStatus.entries.size, ClaimStatus.entries.map { it.labelRes() }.toSet().size)
        assertEquals(StaffRole.entries.size, StaffRole.entries.map { it.labelRes() }.toSet().size)
        assertEquals(StaffAction.entries.size, StaffAction.entries.map { it.labelRes() }.toSet().size)
        assertEquals(PhotoKind.entries.size, PhotoKind.entries.map { it.labelRes() }.toSet().size)
        assertEquals(ActionError.entries.size, ActionError.entries.map { it.messageRes() }.toSet().size)
        assertEquals(3, ClaimSeverity.entries.map { it.toLevel() }.toSet().size)
        assertEquals("alta", ClaimSeverity.ALTA.word())
        assertEquals(
            UiText.Resource(R.string.feature_claims_admin_error_reason),
            ActionRejected(ActionError.REASON_REQUIRED).toActionText(),
        )
        assertNotEquals(UiText.Resource(R.string.feature_claims_admin_error_unknown), AppError.Network().toActionText())
        assertEquals("16/12/2026 12:00", NOW.toLocalText())
    }

    @Test
    fun `formato del tablero`() {
        assertEquals("9,4", decimal(9.43))
        assertTrue(YearMonth.of(2026, 10).label().startsWith("Octubre"))
        assertTrue(YearMonth.of(2026, 10).label().endsWith("2026"))
    }
}
