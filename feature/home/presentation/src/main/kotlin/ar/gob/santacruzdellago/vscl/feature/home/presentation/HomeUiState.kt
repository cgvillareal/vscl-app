package ar.gob.santacruzdellago.vscl.feature.home.presentation

import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.feature.home.domain.CurrentWeather
import ar.gob.santacruzdellago.vscl.feature.home.domain.DayPeriod
import ar.gob.santacruzdellago.vscl.feature.home.domain.Holiday
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherCondition
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class HomeUiState(
    val dayPeriod: DayPeriod = DayPeriod.MORNING,
    val weather: WeatherUi? = null,
    val nextHoliday: HolidayUi? = null,
    val error: UiText? = null,
)

data class WeatherUi(val temperature: String, val condition: WeatherCondition, val isDay: Boolean)

data class HolidayUi(val dateLabel: String, val name: String, val daysUntil: Long)

/**
 * Accesos rápidos del boceto de Inicio. `serviceId` coincide con los ids de `services.json`;
 * la app decide adónde lleva cada uno (Inicio no conoce otros features).
 */
enum class QuickAccess(val serviceId: String?) {
    PAGOS("pagos"),
    RECLAMOS(null),
    GUARDIA_URBANA("guardia-urbana"),
    AMBULANCIA("ambulancia"),
    REGISTRO_CIVIL("registro-civil"),
    LICENCIAS("licencias"),
}

private val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

internal fun CurrentWeather.toUi() = WeatherUi("${temperatureC.roundToInt()}°", condition, isDay)

internal fun Holiday.toUi(today: LocalDate) = HolidayUi(
    dateLabel = date.format(DAY_MONTH),
    name = name,
    daysUntil = ChronoUnit.DAYS.between(today, date),
)
