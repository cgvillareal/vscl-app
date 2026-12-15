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
}
