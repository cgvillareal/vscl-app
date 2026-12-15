package ar.gob.santacruzdellago.vscl.feature.services.data

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeServiceDao
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeSyncMetadataDao
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServiceCategory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstServicesRepositoryTest {

    private val json = """
        {"version":"2026-12-14","items":[
          {"id":"pagos","name":"Pagos","category":"PAYMENTS","url":"https://www.municipalidad.com/vscl/home/menu"},
          {"id":"guardia-urbana","name":"Guardia Urbana","category":"MUNICIPAL","pending":true},
          {"id":"nuevo","name":"Algo nuevo","category":"CATEGORIA_FUTURA"}
        ]}
    """.trimIndent()

    private val serviceDao = FakeServiceDao()
    private val syncDao = FakeSyncMetadataDao()
    private val clock = Clock.fixed(Instant.parse("2026-12-14T12:00:00Z"), ZoneOffset.UTC)
    private val requests = mutableListOf<String?>()

    private fun repository(engine: MockEngine): OfflineFirstServicesRepository {
        val config = NetworkConfig(dataBaseUrl = "https://example.org/")
        val fetcher = ConditionalJsonFetcher(HttpClientFactory.create(engine, config), config)
        return OfflineFirstServicesRepository(fetcher, serviceDao, syncDao, clock)
    }

    private val okEngine = MockEngine { request ->
        requests += request.headers[HttpHeaders.IfNoneMatch]
        if (request.headers[HttpHeaders.IfNoneMatch] == "e1") {
            respond("", HttpStatusCode.NotModified)
        } else {
            respond(json, headers = headersOf(HttpHeaders.ETag, "e1"))
        }
    }

    @Test
    fun `refresca, guarda en la base y la ui lo observa desde ahi`() = runTest {
        val repository = repository(okEngine)
        repository.observeServices().test {
            assertEquals(emptyList<Any>(), awaitItem())

            assertTrue(repository.refresh().isSuccess)

            val services = awaitItem()
            assertEquals(listOf("pagos", "guardia-urbana", "nuevo"), services.map { it.id })
            assertEquals(ServiceCategory.PAYMENTS, services[0].category)
            assertTrue(services[1].pending)
            assertEquals(ServiceCategory.MUNICIPAL, services[2].category)
        }
        assertEquals("e1", syncDao.get("services.json")?.etag)
        assertEquals(clock.millis(), syncDao.get("services.json")?.fetchedAtEpochMillis)
    }

    @Test
    fun `la segunda vez manda el etag y con 304 no toca la base`() = runTest {
        val repository = repository(okEngine)
        repository.refresh()
        val before = serviceDao.rows.value

        assertTrue(repository.refresh().isSuccess)

        assertEquals(listOf(null, "e1"), requests)
        assertEquals(before, serviceDao.rows.value)
    }

    @Test
    fun `sin red devuelve error tipado y conserva lo guardado`() = runTest {
        repository(okEngine).refresh()
        val offline = repository(MockEngine { throw IOException("sin red") })

        val result = offline.refresh()

        assertTrue(result.exceptionOrNull() is AppError.Network)
        assertEquals(3, serviceDao.rows.value.size)
    }
}
