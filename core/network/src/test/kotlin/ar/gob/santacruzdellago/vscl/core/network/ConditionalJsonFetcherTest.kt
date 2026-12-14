package ar.gob.santacruzdellago.vscl.core.network

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConditionalJsonFetcherTest {

    @Serializable
    private data class Meta(val version: String)

    private val config = NetworkConfig(dataBaseUrl = "https://example.org/data/", userAgent = "VSCL-Test")
    private val requests = mutableListOf<HttpRequestData>()

    private fun fetcher(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        ConditionalJsonFetcher(
            HttpClientFactory.create(
                MockEngine { request ->
                    requests += request
                    handler(request)
                },
                config,
            ),
            config,
        )

    @Test
    fun `decodifica el json y devuelve el etag nuevo`() = runTest {
        val fetcher = fetcher {
            respond(
                content = """{"version":"2026-12-14","extra":true}""",
                headers = headersOf(HttpHeaders.ETag, "\"abc\""),
            )
        }

        val result = fetcher.fetch("meta.json", etag = null, Meta.serializer()).getOrThrow()

        assertEquals(ConditionalResponse.Modified(Meta("2026-12-14"), "\"abc\""), result)
        assertEquals("https://example.org/data/meta.json", requests.single().url.toString())
        assertEquals("VSCL-Test", requests.single().headers[HttpHeaders.UserAgent])
        assertNull(requests.single().headers[HttpHeaders.IfNoneMatch])
    }

    @Test
    fun `envia el etag guardado y reconoce el 304`() = runTest {
        val fetcher = fetcher { respond("", HttpStatusCode.NotModified) }

        val result = fetcher.fetch("meta.json", etag = "\"abc\"", Meta.serializer()).getOrThrow()

        assertEquals(ConditionalResponse.NotModified, result)
        assertEquals("\"abc\"", requests.single().headers[HttpHeaders.IfNoneMatch])
    }

    @Test
    fun `un 404 es NotFound`() = runTest {
        val result = fetcher { respondError(HttpStatusCode.NotFound) }.fetch("x.json", null, Meta.serializer())
        assertTrue(result.exceptionOrNull() is AppError.NotFound)
    }

    @Test
    fun `un 500 es Unknown`() = runTest {
        val result = fetcher { respondError(HttpStatusCode.InternalServerError) }
            .fetch("x.json", null, Meta.serializer())
        assertTrue(result.exceptionOrNull() is AppError.Unknown)
    }

    @Test
    fun `sin conexion es Network`() = runTest {
        val result = fetcher { throw IOException("sin red") }.fetch("x.json", null, Meta.serializer())
        assertTrue(result.exceptionOrNull() is AppError.Network)
    }

    @Test
    fun `json roto es Unknown`() = runTest {
        val result = fetcher { respond("{no es json") }.fetch("x.json", null, Meta.serializer())
        assertTrue(result.exceptionOrNull() is AppError.Unknown)
    }
}
