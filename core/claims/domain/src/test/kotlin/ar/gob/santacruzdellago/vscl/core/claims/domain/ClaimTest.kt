package ar.gob.santacruzdellago.vscl.core.claims.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaimTest {

    private val created = Instant.parse("2026-12-01T12:00:00Z")
    private val claim = Claim(
        id = "c1",
        code = "R-2026-000123",
        typeName = "Bache",
        status = ClaimStatus.EN_CURSO,
        severity = ClaimSeverity.MEDIA,
        reportedSeverity = ClaimSeverity.ALTA,
        description = "Pozo que corta media calle",
        areaName = "Obras Públicas",
        createdAt = created,
        dueAt = Instant.parse("2026-12-11T12:00:00Z"),
        timeline = listOf(
            ClaimEvent(
                ClaimEvent.Kind.STATUS,
                toStatus = ClaimStatus.ASIGNADO,
                areaName = "Obras Públicas",
                createdAt = created,
            ),
            ClaimEvent(
                kind = ClaimEvent.Kind.SEVERITY,
                fromSeverity = ClaimSeverity.ALTA,
                toSeverity = ClaimSeverity.MEDIA,
                publicNote = "El bache no impide circular",
                createdAt = created.plusSeconds(3_600),
            ),
        ),
    )

    @Test
    fun `semaforo solo para reclamos abiertos, enviados y con plazo`() {
        val now = Instant.parse("2026-12-03T12:00:00Z")
        assertEquals(DeadlineLight.GREEN, claim.deadlineLight(now))
        assertNull(claim.copy(status = ClaimStatus.RESUELTO).deadlineLight(now))
        assertNull(claim.copy(dueAt = null).deadlineLight(now))
        assertNull(claim.copy(syncState = SyncState.PENDING, code = null).deadlineLight(now))
    }

    @Test
    fun `explica el ajuste de severidad con el motivo del area`() {
        assertTrue(claim.severityAdjusted)
        assertEquals("El bache no impide circular", claim.severityReason())
        val unchanged = claim.copy(severity = ClaimSeverity.ALTA, timeline = emptyList())
        assertFalse(unchanged.severityAdjusted)
        assertNull(unchanged.severityReason())
    }

    @Test
    fun `duplicado cercano y rechazo del servidor`() {
        val nearby =
            NearbyClaim(
                "c1",
                "R-2026-000123",
                ClaimStatus.ASIGNADO,
                ClaimSeverity.MEDIA,
                2,
                24.0,
                isMine = false,
                isFollowing = false,
            )
        assertTrue(nearby.distanceMeters <= ClaimRules.DUPLICATE_RADIUS_METERS)
        val failed = claim.copy(syncState = SyncState.FAILED, rejection = SubmitRejection.DAILY_LIMIT)
        assertEquals(SubmitRejection.DAILY_LIMIT, failed.rejection)
        assertEquals(6, SubmitRejection.entries.size)
    }

    @Test
    fun `quien hizo el reclamo lo califica y lo puede reabrir durante 7 dias`() {
        val resolvedAt = Instant.parse("2026-12-10T15:00:00Z")
        val resolved = claim.copy(status = ClaimStatus.RESUELTO, resolvedAt = resolvedAt)

        assertTrue(resolved.canRate)
        assertEquals(7, resolved.reopenDaysLeft(resolvedAt))
        assertEquals(6, resolved.reopenDaysLeft(resolvedAt.plusSeconds(86_400)))
        assertEquals(1, resolved.reopenDaysLeft(resolvedAt.plus(REOPEN_WINDOW).minusSeconds(60)))
        assertNull(resolved.reopenDaysLeft(resolvedAt.plus(REOPEN_WINDOW)))
    }

    @Test
    fun `quien se sumo o un reclamo abierto no se califica ni se reabre`() {
        val resolvedAt = Instant.parse("2026-12-10T15:00:00Z")
        val followed = claim.copy(status = ClaimStatus.RESUELTO, resolvedAt = resolvedAt, isMine = false)
        assertFalse(followed.canRate)
        assertNull(followed.reopenDaysLeft(resolvedAt))
        assertFalse(claim.canRate)
        assertNull(claim.reopenDaysLeft(resolvedAt))
        assertNull(claim.copy(status = ClaimStatus.RESUELTO).reopenDaysLeft(resolvedAt))
    }
}
