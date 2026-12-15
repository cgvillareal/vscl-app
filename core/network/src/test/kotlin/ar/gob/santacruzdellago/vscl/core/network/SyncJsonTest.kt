package ar.gob.santacruzdellago.vscl.core.network

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncJsonTest {

    private val config = NetworkConfig(dataBaseUrl = "https://example.org/", userAgent = "test")

    private fun fetcher(engine: MockEngine) = ConditionalJsonFetcher(HttpClientFactory.create(engine, config), config)

    @Test
    fun `guarda el cuerpo y el etag cuando hay datos nuevos`() = runTest {
        val stored = mutableListOf<Pair<DatasetDto<String>, String?>>()
        val engine = MockEngine {
            respond("""{"version":"v1","items":["a","b"]}""", headers = headersOf(HttpHeaders.ETag, "e1"))
        }

        val result = fetcher(engine).sync("x.json", null, DatasetDto.serializer(String.serializer())) { body, etag ->
            stored += body to etag
        }

        assertTrue(result.isSuccess)
        assertEquals(listOf(DatasetDto("v1", listOf("a", "b")) to "e1"), stored)
    }

    @Test
    fun `con 304 no guarda nada`() = runTest {
        var calls = 0
        val result = fetcher(MockEngine { respond("", HttpStatusCode.NotModified) })
            .sync("x.json", "e1", DatasetDto.serializer(String.serializer())) { _, _ -> calls++ }
        assertTrue(result.isSuccess)
        assertEquals(0, calls)
    }

    @Test
    fun `propaga el error de red y el error al guardar`() = runTest {
        val notFound = fetcher(MockEngine { respond("", HttpStatusCode.NotFound) })
            .sync("x.json", null, DatasetDto.serializer(String.serializer())) { _, _ -> }
        assertTrue(notFound.exceptionOrNull() is AppError.NotFound)

        val failedStore = fetcher(MockEngine { respond("""{"version":"v1","items":[]}""") })
            .sync("x.json", null, DatasetDto.serializer(String.serializer())) { _, _ -> error("disco lleno") }
        assertTrue(failedStore.exceptionOrNull() is AppError.Unknown)
    }
}
