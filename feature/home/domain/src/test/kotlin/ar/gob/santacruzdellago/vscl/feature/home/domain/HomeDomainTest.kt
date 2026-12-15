package ar.gob.santacruzdellago.vscl.feature.home.domain

import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDomainTest {

    private val zone = ZoneId.of("America/Argentina/Cordoba")
    private fun clockAt(date: String) =
        Clock.fixed(ZonedDateTime.of(LocalDate.parse(date), LocalTime.NOON, zone).toInstant(), zone)

    private class FakeHolidays : HolidaysRepository {
        val holidays = MutableStateFlow<List<Holiday>>(emptyList())
        val years = mutableListOf<Int>()
        override fun observeFrom(date: LocalDate): Flow<List<Holiday>> = holidays.map { list ->
            list.filter {
                it.date >=
                    date
            }
        }
        override suspend fun ensureYear(year: Int): Result<Unit> {
            years += year
            return if (year > 2026) Result.failure(IllegalStateException("no publicado")) else Result.success(Unit)
        }
    }

    @Test
    fun `codigos WMO`() {
        assertEquals(WeatherCondition.CLEAR, WeatherCondition.fromWmoCode(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmoCode(2))
        assertEquals(WeatherCondition.CLOUDY, WeatherCondition.fromWmoCode(3))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmoCode(45))
        assertEquals(WeatherCondition.DRIZZLE, WeatherCondition.fromWmoCode(53))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmoCode(81))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmoCode(75))
        assertEquals(WeatherCondition.STORM, WeatherCondition.fromWmoCode(95))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromWmoCode(42))
    }

    @Test
    fun `saludo segun la hora`() {
        assertEquals(DayPeriod.NIGHT, DayPeriod.of(LocalTime.of(4, 59)))
        assertEquals(DayPeriod.MORNING, DayPeriod.of(LocalTime.of(5, 0)))
        assertEquals(DayPeriod.AFTERNOON, DayPeriod.of(LocalTime.NOON))
        assertEquals(DayPeriod.NIGHT, DayPeriod.of(LocalTime.of(20, 0)))
    }

    @Test
    fun `proximo feriado desde hoy incluido`() = runTest {
        val repository = FakeHolidays()
        repository.holidays.value = listOf(
            Holiday(LocalDate.parse("2026-11-20"), "Soberanía Nacional", HolidayType.TRASLADABLE),
            Holiday(LocalDate.parse("2026-12-08"), "Inmaculada Concepción", HolidayType.INAMOVIBLE),
        )
        assertEquals("Soberanía Nacional", GetNextHolidayUseCase(repository, clockAt("2026-11-20"))().first()?.name)
        assertEquals("Inmaculada Concepción", GetNextHolidayUseCase(repository, clockAt("2026-11-21"))().first()?.name)
        assertNull(GetNextHolidayUseCase(repository, clockAt("2026-12-09"))().first())
    }

    @Test
    fun `refresca este anio y el siguiente sin fallar si el siguiente no existe`() = runTest {
        val repository = FakeHolidays()
        val result = GetNextHolidayUseCase(repository, clockAt("2026-12-14")).refresh()
        assertTrue(result.isSuccess)
        assertEquals(listOf(2026, 2027), repository.years)
    }
}
