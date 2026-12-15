package ar.gob.santacruzdellago.vscl.core.claims.domain

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.ASIGNADO
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.DERIVADO
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.EN_CURSO
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.EN_ESPERA
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.REABIERTO
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.RECHAZADO
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.RECIBIDO
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus.RESUELTO
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaimStatusTest {

    private fun next(status: ClaimStatus) = ClaimStatus.entries.filter { status.canMoveTo(it) }

    @Test
    fun `transiciones del plan`() {
        assertEquals(listOf(ASIGNADO, RECHAZADO), next(RECIBIDO))
        assertEquals(listOf(EN_CURSO, DERIVADO, RECHAZADO), next(ASIGNADO))
        assertEquals(listOf(ASIGNADO, RESUELTO), next(DERIVADO))
        assertEquals(listOf(EN_ESPERA, RESUELTO), next(EN_CURSO))
        assertEquals(listOf(EN_CURSO), next(EN_ESPERA))
        assertEquals(listOf(EN_CURSO), next(REABIERTO))
    }

    @Test
    fun `un reclamo resuelto solo puede reabrirse y uno rechazado es terminal`() {
        assertEquals(listOf(REABIERTO), next(RESUELTO))
        assertEquals(emptyList<ClaimStatus>(), next(RECHAZADO))
        assertFalse(RESUELTO.isOpen)
        assertFalse(RECHAZADO.isOpen)
        assertTrue(EN_ESPERA.isOpen)
    }

    @Test
    fun `rechazar, derivar y pausar exigen motivo`() {
        assertEquals(setOf(RECHAZADO, DERIVADO, EN_ESPERA), ClaimStatus.entries.filter { it.requiresReason }.toSet())
    }

    @Test
    fun `semaforo del plazo`() {
        val start = Instant.parse("2026-12-01T12:00:00Z")
        val due = Instant.parse("2026-12-11T12:00:00Z")
        assertEquals(DeadlineLight.GREEN, DeadlineLight.of(start, due, Instant.parse("2026-12-05T12:00:00Z")))
        assertEquals(DeadlineLight.YELLOW, DeadlineLight.of(start, due, Instant.parse("2026-12-07T12:00:00Z")))
        assertEquals(DeadlineLight.RED, DeadlineLight.of(start, due, due))
        val half = Instant.parse("2026-12-06T12:00:00Z")
        assertEquals(DeadlineLight.YELLOW, DeadlineLight.of(start, due, half))
    }
}
