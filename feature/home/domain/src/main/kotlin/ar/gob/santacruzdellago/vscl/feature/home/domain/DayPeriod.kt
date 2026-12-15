package ar.gob.santacruzdellago.vscl.feature.home.domain

import java.time.LocalTime

/** Para el saludo de Inicio: “Buen día”, “Buenas tardes”, “Buenas noches”. */
enum class DayPeriod {
    MORNING,
    AFTERNOON,
    NIGHT,
    ;

    companion object {
        private val MORNING_START: LocalTime = LocalTime.of(5, 0)
        private val AFTERNOON_START: LocalTime = LocalTime.NOON
        private val NIGHT_START: LocalTime = LocalTime.of(20, 0)

        fun of(time: LocalTime): DayPeriod = when {
            time < MORNING_START || time >= NIGHT_START -> NIGHT
            time < AFTERNOON_START -> MORNING
            else -> AFTERNOON
        }
    }
}
