package ar.gob.santacruzdellago.vscl.feature.home.domain

import java.time.LocalDateTime

/** Estados agrupados de los códigos WMO que devuelve Open-Meteo. */
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    STORM,
    UNKNOWN,
    ;

    companion object {
        /** https://open-meteo.com/en/docs (WMO Weather interpretation codes). */
        @Suppress("MagicNumber", "CyclomaticComplexMethod")
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57 -> DRIZZLE
            61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> STORM
            else -> UNKNOWN
        }
    }
}

data class CurrentWeather(
    val temperatureC: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val observedAt: LocalDateTime,
)
