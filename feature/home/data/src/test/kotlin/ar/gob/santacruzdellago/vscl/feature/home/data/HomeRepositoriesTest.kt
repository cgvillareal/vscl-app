package ar.gob.santacruzdellago.vscl.feature.home.data

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeHolidayDao
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeWeatherDao
import ar.gob.santacruzdellago.vscl.feature.home.domain.HolidayType
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherCondition
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRepositoriesTest {

    private val config =
        NetworkConfig(weatherBaseUrl = "https://meteo.test/v1/", holidaysBaseUrl = "https://feriados.test/v1/")
    private val requests = mutableListOf<HttpRequestData>()

    private fun client(handler: (HttpRequestData) -> Pair<String, HttpStatusCode>) = HttpClientFactory.create(
        MockEngine { request ->
            requests += request
            val (body, status) = handler(request)
            respond(body, status, io.ktor.http.headersOf("Content-Type", "application/json"))
        },
        config,
    )

    @Test
    fun `clima de Open-Meteo con las coordenadas de la localidad`() = runTest {
        val dao = FakeWeatherDao()
        val json = """
            {"current":{"time":"2026-12-14T22:00","interval":900,
            "temperature_2m":16.9,"weather_code":0,"is_day":0}}
        """.trimIndent()
        val repository = WeatherRepositoryImpl(client { json to HttpStatusCode.OK }, config, dao)

        assertNull(repository.observeCurrent().first())
        assertTrue(repository.refresh().isSuccess)

        val weather = repository.observeCurrent().first()!!
        assertEquals(16.9, weather.temperatureC, 0.0)
        assertEquals(WeatherCondition.CLEAR, weather.condition)
        assertEquals(false, weather.isDay)
        assertEquals(LocalDateTime.parse("2026-12-14T22:00"), weather.observedAt)
        val url = requests.single().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("-31.3702739", url.parameters["latitude"])
        assertEquals("America/Argentina/Cordoba", url.parameters["timezone"])
    }

    @Test
    fun `clima sin red conserva el ultimo`() = runTest {
        val dao = FakeWeatherDao()
        val ok = """{"current":{"time":"2026-12-14T08:00","temperature_2m":12.0,"weather_code":61,"is_day":1}}"""
        WeatherRepositoryImpl(client { ok to HttpStatusCode.OK }, config, dao).refresh()
        val offline =
            WeatherRepositoryImpl(HttpClientFactory.create(MockEngine { throw IOException("x") }, config), config, dao)

        assertTrue(offline.refresh().exceptionOrNull() is AppError.Network)
        assertEquals(WeatherCondition.RAIN, offline.observeCurrent().first()?.condition)
    }

    @Test
    fun `feriados se descargan una sola vez por anio`() = runTest {
        val dao = FakeHolidayDao()
        val json = """[
            {"fecha":"2026-11-20","tipo":"trasladable","nombre":"Día de la Soberanía Nacional"},
            {"fecha":"2026-03-23","tipo":"puente","nombre":"Puente turístico no laborable"},
            {"fecha":"2026-12-08","tipo":"inamovible","nombre":"Inmaculada Concepción de María"},
            {"fecha":"2026-12-31","tipo":"nuevo-tipo","nombre":"Algo"}
        ]"""
        val repository = HolidaysRepositoryImpl(client { json to HttpStatusCode.OK }, config, dao)

        assertTrue(repository.ensureYear(2026).isSuccess)
        assertTrue(repository.ensureYear(2026).isSuccess)

        assertEquals(1, requests.size)
        assertEquals("/v1/feriados/2026", requests.single().url.encodedPath)
        val upcoming = repository.observeFrom(LocalDate.parse("2026-11-01")).first()
        assertEquals(
            listOf(HolidayType.TRASLADABLE, HolidayType.INAMOVIBLE, HolidayType.OTRO),
            upcoming.map {
                it.type
            },
        )
    }

    @Test
    fun `anio no publicado es NotFound`() = runTest {
        val repository = HolidaysRepositoryImpl(client { "" to HttpStatusCode.NotFound }, config, FakeHolidayDao())
        assertTrue(repository.ensureYear(2027).exceptionOrNull() is AppError.NotFound)
    }
}
