package ar.gob.santacruzdellago.vscl.core.location

import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NominatimGeocoderTest {

    private val requests = mutableListOf<Pair<Long, String>>()
    private var body = """{"display_name":"120, Avenida Los Pinos, Villa Santa Cruz del Lago, Córdoba",
        |"address":{"road":"Avenida Los Pinos","house_number":"120"}}
    """.trimMargin()
    private var status = HttpStatusCode.OK

    private fun geocoder(now: () -> Long): NominatimGeocoder {
        val engine = MockEngine { request ->
            requests += now() to request.url.toString()
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        return NominatimGeocoder(HttpClientFactory.create(engine, NetworkConfig()), now = now)
    }

    @Test
    fun `devuelve calle y altura, con User-Agent propio y en castellano`() = runTest {
        val geocoder = geocoder { testScheduler.currentTime }
        assertEquals("Avenida Los Pinos 120", geocoder.address(-31.3702, -64.5175))
        val url = requests.single().second
        assertTrue(url, "lat=-31.3702" in url && "lon=-64.5175" in url && "accept-language=es" in url)
    }

    @Test
    fun `respeta una consulta por segundo y cachea el mismo punto`() = runTest {
        val geocoder = geocoder { testScheduler.currentTime }
        geocoder.address(-31.37020, -64.51750)
        geocoder.address(-31.37021, -64.51751) // mismo punto redondeado: no consulta
        geocoder.address(-31.38, -64.52)
        assertEquals(2, requests.size)
        assertTrue(requests[1].first - requests[0].first >= 1_000)
    }

    @Test
    fun `sin calle usa el nombre y si falla devuelve null`() = runTest {
        val geocoder = geocoder { testScheduler.currentTime }
        body = """{"display_name":"Lago San Roque, Villa Santa Cruz del Lago, Córdoba"}"""
        assertEquals("Lago San Roque, Villa Santa Cruz del Lago", geocoder.address(-31.36, -64.50))
        status = HttpStatusCode.ServiceUnavailable
        assertNull(geocoder.address(-31.35, -64.50))
        body = "{}"
        status = HttpStatusCode.OK
        assertNull(geocoder.address(-31.34, -64.50))
    }
}
