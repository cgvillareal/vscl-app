package ar.gob.santacruzdellago.vscl.feature.tourism.data

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeListingDao
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeSyncMetadataDao
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Contact
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstTourismRepositoryTest {

    private val accommodations = """
        {"version":"2026-12-14","items":[
          {"id":"aloj-564","name":"Cabañas Rosas del Lago","type":"ACCOMMODATION","license":"564",
           "imageUrl":"https://example.org/rosas.jpg","whatsapp":"+5493541610200",
           "mapsUrl":"https://maps.app.goo.gl/x8pSHNvApwVCUW8g6","lat":-31.3684542,"lng":-64.5157734,"warnings":[]},
          {"id":"aloj-989","name":"Cabañas Lo del Chavo","type":"ACCOMMODATION","license":"989",
           "facebook":"https://facebook.com/elfaro","warnings":["SHARED_SOCIAL_LINK","EMPTY_WHATSAPP"],"futuro":"ignorado"}
        ]}
    """.trimIndent()
    private val gastronomy = """
        {"version":"2026-12-14","items":[
          {"id":"gast-237","name":"Parrila Daniel","type":"GASTRONOMY","license":"237","categories":["Restaurante","Parrilla"]}
        ]}
    """.trimIndent()

    private val listingDao = FakeListingDao()
    private val syncDao = FakeSyncMetadataDao()

    private fun repository(gastronomyStatus: HttpStatusCode = HttpStatusCode.OK): OfflineFirstTourismRepository {
        val engine = MockEngine { request ->
            when (request.url.encodedPath.substringAfterLast('/')) {
                "accommodations.json" -> respond(accommodations)

                else -> if (gastronomyStatus ==
                    HttpStatusCode.OK
                ) {
                    respond(gastronomy)
                } else {
                    respondError(gastronomyStatus)
                }
            }
        }
        val config = NetworkConfig(dataBaseUrl = "https://example.org/")
        return OfflineFirstTourismRepository(
            ConditionalJsonFetcher(HttpClientFactory.create(engine, config), config),
            listingDao,
            syncDao,
            Clock.systemUTC(),
        )
    }

    @Test
    fun `guarda los dos archivos y arma contacto, ubicacion y redes compartidas`() = runTest {
        val repository = repository()
        assertTrue(repository.refresh().isSuccess)

        val (rosas, chavo) = repository.observeListings(ListingType.ACCOMMODATION).first()
        assertEquals(GeoPoint(-31.3684542, -64.5157734), rosas.location)
        assertEquals(
            Contact(whatsapp = "+5493541610200", mapsUrl = "https://maps.app.goo.gl/x8pSHNvApwVCUW8g6"),
            rosas.contact,
        )
        assertFalse(rosas.sharedSocialLink)
        assertNull(chavo.location)
        assertTrue(chavo.sharedSocialLink)

        val parrilla = repository.observeListing("gast-237").first()!!
        assertEquals(ListingType.GASTRONOMY, parrilla.type)
        assertEquals(listOf("Restaurante", "Parrilla"), parrilla.categories)
        assertEquals("2026-12-14", syncDao.get("gastronomy.json")?.version)
    }

    @Test
    fun `si falla un archivo informa el error y conserva el otro`() = runTest {
        val result = repository(gastronomyStatus = HttpStatusCode.ServiceUnavailable).refresh()

        assertTrue(result.exceptionOrNull() is AppError)
        assertEquals(2, repository().observeListings(ListingType.ACCOMMODATION).first().size)
        assertNull(repository().observeListing("gast-237").first())
    }
}
