package ar.gob.santacruzdellago.vscl.feature.home.presentation

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.home.domain.CurrentWeather
import ar.gob.santacruzdellago.vscl.feature.home.domain.DayPeriod
import ar.gob.santacruzdellago.vscl.feature.home.domain.GetNextHolidayUseCase
import ar.gob.santacruzdellago.vscl.feature.home.domain.Holiday
import ar.gob.santacruzdellago.vscl.feature.home.domain.HolidayType
import ar.gob.santacruzdellago.vscl.feature.home.domain.HolidaysRepository
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherCondition
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.of("America/Argentina/Cordoba")
    private val clock = Clock.fixed(LocalDateTime.parse("2026-11-14T09:30").atZone(zone).toInstant(), zone)

    private class FakeWeather : WeatherRepository {
        val current = MutableStateFlow<CurrentWeather?>(null)
        var fail = false
        override fun observeCurrent(): Flow<CurrentWeather?> = current
        override suspend fun refresh(): Result<Unit> =
            if (fail) Result.failure(AppError.Network()) else Result.success(Unit)
    }

    private class FakeHolidays : HolidaysRepository {
        val holidays = MutableStateFlow<List<Holiday>>(emptyList())
        override fun observeFrom(date: LocalDate): Flow<List<Holiday>> = holidays.map { list ->
            list.filter {
                it.date >=
                    date
            }
        }
        override suspend fun ensureYear(year: Int): Result<Unit> = Result.success(Unit)
    }

    private val weather = FakeWeather()
    private val holidays = FakeHolidays()
    private fun viewModel() = HomeViewModel(GetNextHolidayUseCase(holidays, clock), weather, clock)

    @Test
    fun `saludo, clima redondeado y proximo feriado con dias que faltan`() = runTest {
        weather.current.value =
            CurrentWeather(23.6, WeatherCondition.CLEAR, true, LocalDateTime.parse("2026-11-14T09:00"))
        holidays.holidays.value = listOf(
            Holiday(LocalDate.parse("2026-07-09"), "Independencia", HolidayType.INAMOVIBLE),
            Holiday(LocalDate.parse("2026-11-20"), "Día de la Soberanía Nacional", HolidayType.TRASLADABLE),
        )
        viewModel().uiState.test {
            val state = expectMostRecentItem()
            assertEquals(DayPeriod.MORNING, state.dayPeriod)
            assertEquals(WeatherUi("24°", WeatherCondition.CLEAR, true), state.weather)
            assertEquals(HolidayUi("20/11", "Día de la Soberanía Nacional", 6), state.nextHoliday)
            assertNull(state.error)
        }
    }

    @Test
    fun `sin red y sin datos guardados muestra el aviso y nada inventado`() = runTest {
        weather.fail = true
        val vm = viewModel()
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertNotNull(state.error)
            assertNull(state.weather)
            assertNull(state.nextHoliday)

            weather.fail = false
            vm.refresh()
            assertNull(expectMostRecentItem().error)
        }
    }
}
