package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InboxClaimTest {
    @Test
    fun `la bandeja ordena por severidad, vencimiento y vecinos sumados`() {
        val claims = listOf(
            inboxClaim("baja", severity = ClaimSeverity.BAJA, dueAt = NOW),
            inboxClaim("media-lejos", dueAt = NOW.plusSeconds(9_000)),
            inboxClaim("media-sin-plazo", dueAt = null),
            inboxClaim("media-cerca", dueAt = NOW.plusSeconds(100)),
            inboxClaim("media-cerca-sumados", dueAt = NOW.plusSeconds(100), followers = 3),
            inboxClaim("alta", severity = ClaimSeverity.ALTA, dueAt = NOW.plusSeconds(99_000)),
        )
        assertEquals(
            listOf("alta", "media-cerca-sumados", "media-cerca", "media-lejos", "media-sin-plazo", "baja"),
            claims.sortedWith(InboxOrder).map { it.id },
        )
    }

    @Test
    fun `vencido, en espera y cerrados`() {
        val vencido = inboxClaim(dueAt = NOW.minusSeconds(1))
        assertTrue(vencido.isOverdue(NOW))
        assertFalse(vencido.copy(status = ClaimStatus.EN_ESPERA).isOverdue(NOW))
        assertFalse(vencido.copy(status = ClaimStatus.RESUELTO).isOverdue(NOW))
        assertFalse(inboxClaim(dueAt = null).isOverdue(NOW))
        assertEquals(DeadlineLight.RED, vencido.deadlineLight(NOW))
        assertNull(vencido.copy(status = ClaimStatus.RECHAZADO).deadlineLight(NOW))
    }

    @Test
    fun `severidad para revisar si no está confirmada o un vecino sumado marcó más`() {
        assertTrue(inboxClaim(confirmed = false).needsSeverityReview)
        assertTrue(inboxClaim(followersMax = ClaimSeverity.ALTA).needsSeverityReview)
        assertFalse(inboxClaim(followersMax = ClaimSeverity.BAJA).needsSeverityReview)
        assertFalse(inboxClaim().needsSeverityReview)
        assertFalse(inboxClaim(confirmed = false, status = ClaimStatus.RESUELTO).needsSeverityReview)
    }

    @Test
    fun `medida inmediata pendiente y sin tomar`() {
        assertTrue(inboxClaim(mitigationDueAt = NOW).mitigationPending)
        assertFalse(inboxClaim(mitigationDueAt = NOW, mitigatedAt = NOW).mitigationPending)
        assertTrue(inboxClaim().isUnassigned)
        assertFalse(inboxClaim(assignee = "u1").isUnassigned)
    }

    @Test
    fun `filtros combinados y resumen`() {
        val claims = listOf(
            inboxClaim("a", severity = ClaimSeverity.ALTA, assignee = "u1"),
            inboxClaim("b", dueAt = NOW.minusSeconds(60)),
            inboxClaim("c", confirmed = false, typeId = 5, status = ClaimStatus.RECIBIDO),
            inboxClaim("d", status = ClaimStatus.RESUELTO),
        )
        assertEquals(listOf("a", "b", "c"), InboxFilter().apply(claims, NOW).map { it.id })
        assertEquals(4, InboxFilter(includeClosed = true).apply(claims, NOW).size)
        assertEquals(listOf("a"), InboxFilter(severities = setOf(ClaimSeverity.ALTA)).apply(claims, NOW).map { it.id })
        assertEquals(listOf("b"), InboxFilter(onlyOverdue = true).apply(claims, NOW).map { it.id })
        assertEquals(listOf("b", "c"), InboxFilter(onlyUnassigned = true).apply(claims, NOW).map { it.id })
        assertEquals(listOf("c"), InboxFilter(onlyUnconfirmed = true).apply(claims, NOW).map { it.id })
        assertEquals(listOf("c"), InboxFilter(typeIds = setOf(5)).apply(claims, NOW).map { it.id })
        assertEquals(listOf("c"), InboxFilter(statuses = setOf(ClaimStatus.RECIBIDO)).apply(claims, NOW).map { it.id })
        assertFalse(InboxFilter().isActive)
        assertTrue(InboxFilter(onlyOverdue = true).isActive)
        assertEquals(InboxSummary(open = 3, high = 1, overdue = 1), InboxSummary.of(claims, NOW))
    }
}
