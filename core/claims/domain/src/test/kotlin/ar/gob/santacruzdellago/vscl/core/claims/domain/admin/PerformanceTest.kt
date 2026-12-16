package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PerformanceTest {
    private fun row(id: Int, open: Int, overdue: Int, resolved: Int, pct: Double?, rating: Double?) = AreaPerformance(
        areaId = id, areaName = "Área $id", open = open, overdue = overdue, highOpen = 0, created = resolved,
        resolved = resolved, avgFirstResponseHours = null, avgResolutionDays = null, withinDeadlinePct = pct,
        mitigatedOnTimePct = null, highReclassifiedPct = null, avgRating = rating,
    )

    @Test
    fun `los totales suman abiertos y ponderan porcentajes por resueltos`() {
        val totals = DashboardTotals.of(listOf(row(1, 10, 2, 30, 90.0, 4.0), row(2, 14, 1, 10, 50.0, null)))
        assertEquals(24, totals.open)
        assertEquals(3, totals.overdue)
        assertEquals(80.0, totals.withinDeadlinePct!!, 0.001)
        assertEquals(4.0, totals.avgRating!!, 0.001)
        assertNull(totals.mitigatedOnTimePct)
        assertNull(totals.avgFirstResponseHours)
        assertNull(DashboardTotals.of(emptyList()).withinDeadlinePct)
    }

    @Test
    fun `el período es el mes en hora de Córdoba`() {
        val period = DashboardPeriod.current(LocalDate.of(2026, 10, 14))
        assertEquals(YearMonth.of(2026, 10), period.month)
        assertEquals(Instant.parse("2026-10-01T03:00:00Z"), period.from)
        assertEquals(Instant.parse("2026-11-01T03:00:00Z"), period.to)
        assertEquals(YearMonth.of(2026, 9), period.previous().month)
        assertEquals(YearMonth.of(2026, 11), period.next().month)
    }
}
