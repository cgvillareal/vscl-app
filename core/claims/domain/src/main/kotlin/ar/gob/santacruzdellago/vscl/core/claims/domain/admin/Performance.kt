package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Métricas de un área en un período (función `area_performance`). Null = sin datos en el período. */
data class AreaPerformance(
    val areaId: Int,
    val areaName: String,
    val open: Int,
    val overdue: Int,
    val highOpen: Int,
    val created: Int,
    val resolved: Int,
    val avgFirstResponseHours: Double?,
    val avgResolutionDays: Double?,
    val withinDeadlinePct: Double?,
    val mitigatedOnTimePct: Double?,
    val highReclassifiedPct: Double?,
    val avgRating: Double?,
)

/** Totales del tablero (boceto 13) a partir de las filas por área. */
data class DashboardTotals(
    val open: Int,
    val overdue: Int,
    val withinDeadlinePct: Double?,
    val avgRating: Double?,
    val avgFirstResponseHours: Double?,
    val mitigatedOnTimePct: Double?,
    val highReclassifiedPct: Double?,
) {
    companion object {
        /** Los porcentajes y promedios se ponderan por reclamos resueltos o creados de cada área. */
        fun of(rows: List<AreaPerformance>) = DashboardTotals(
            open = rows.sumOf { it.open },
            overdue = rows.sumOf { it.overdue },
            withinDeadlinePct = rows.weighted({ it.withinDeadlinePct }, { it.resolved }),
            avgRating = rows.weighted({ it.avgRating }, { it.resolved }),
            avgFirstResponseHours = rows.weighted({ it.avgFirstResponseHours }, { it.created }),
            mitigatedOnTimePct = rows.weighted({ it.mitigatedOnTimePct }, { it.created }),
            highReclassifiedPct = rows.weighted({ it.highReclassifiedPct }, { it.created }),
        )

        private fun List<AreaPerformance>.weighted(
            value: (AreaPerformance) -> Double?,
            weight: (AreaPerformance) -> Int,
        ): Double? {
            val pairs = mapNotNull { row -> value(row)?.let { it to weight(row).coerceAtLeast(1) } }
            if (pairs.isEmpty()) return null
            return pairs.sumOf { (v, w) -> v * w } / pairs.sumOf { it.second }
        }
    }
}

/** Período del tablero: un mes calendario en hora de Córdoba. */
data class DashboardPeriod(val month: YearMonth) {
    val from: Instant get() = month.atDay(1).atStartOfDay(ZONE).toInstant()
    val to: Instant get() = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant()

    fun previous() = DashboardPeriod(month.minusMonths(1))
    fun next() = DashboardPeriod(month.plusMonths(1))

    companion object {
        val ZONE: ZoneId = ZoneId.of("America/Argentina/Cordoba")
        fun current(today: LocalDate) = DashboardPeriod(YearMonth.from(today))
    }
}
