package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.ACCEPT
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.ADJUST_SEVERITY
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.ASSIGN
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.CONFIRM_SEVERITY
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.DERIVE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.MITIGATE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.NOTE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.PAUSE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.REJECT
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.REOPEN
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.RESOLVE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.RESUME
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.TAKE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StaffActionTest {
    @Test
    fun `el agente toma, pausa y resuelve, pero no asigna ni ajusta`() {
        assertEquals(listOf(TAKE, NOTE), inboxClaim().availableActions(StaffRole.AGENTE))
        assertEquals(
            listOf(PAUSE, RESOLVE, NOTE),
            inboxClaim(status = ClaimStatus.EN_CURSO).availableActions(StaffRole.AGENTE),
        )
        assertEquals(
            listOf(RESUME, NOTE),
            inboxClaim(status = ClaimStatus.EN_ESPERA).availableActions(StaffRole.AGENTE),
        )
    }

    @Test
    fun `el supervisor además deriva, rechaza, asigna y ajusta la severidad`() {
        assertEquals(
            listOf(CONFIRM_SEVERITY, ADJUST_SEVERITY, TAKE, DERIVE, REJECT, ASSIGN, NOTE),
            inboxClaim(confirmed = false).availableActions(StaffRole.SUPERVISOR),
        )
    }

    @Test
    fun `mesa de entradas hace el triage de Otros`() {
        val recibido = inboxClaim(status = ClaimStatus.RECIBIDO, confirmed = false)
        assertEquals(
            listOf(CONFIRM_SEVERITY, ADJUST_SEVERITY, ACCEPT, REJECT, NOTE),
            recibido.availableActions(StaffRole.MESA_ENTRADAS),
        )
        assertEquals(listOf(NOTE), recibido.availableActions(StaffRole.AGENTE))
    }

    @Test
    fun `zona asegurada solo en altas sin medida`() {
        val alta = inboxClaim(severity = ClaimSeverity.ALTA, mitigationDueAt = NOW)
        assertTrue(MITIGATE in alta.availableActions(StaffRole.AGENTE))
        assertFalse(MITIGATE in alta.copy(mitigatedAt = NOW).availableActions(StaffRole.AGENTE))
        assertFalse(MITIGATE in inboxClaim().availableActions(StaffRole.AGENTE))
    }

    @Test
    fun `resuelto solo admite reabrir al admin`() {
        val resuelto = inboxClaim(status = ClaimStatus.RESUELTO)
        assertEquals(listOf(NOTE), resuelto.availableActions(StaffRole.SUPERVISOR))
        assertEquals(listOf(REOPEN, NOTE), resuelto.availableActions(StaffRole.ADMIN))
    }

    @Test
    fun `motivos y errores del servidor`() {
        assertTrue(REJECT.requiresReason && DERIVE.requiresReason && PAUSE.requiresReason)
        assertFalse(TAKE.requiresReason)
        assertEquals(ActionError.FORBIDDEN, ActionError.of("FORBIDDEN"))
        assertEquals(ActionError.UNKNOWN, ActionError.of("OTRA_COSA"))
        assertEquals(ActionError.UNKNOWN, ActionError.of(null))
        assertEquals("REASON_REQUIRED", ActionRejected(ActionError.REASON_REQUIRED).message)
        assertTrue(StaffRole.ADMIN.seesAllAreas && StaffRole.MESA_ENTRADAS.seesAllAreas)
        assertFalse(StaffRole.SUPERVISOR.seesAllAreas)
    }
}
