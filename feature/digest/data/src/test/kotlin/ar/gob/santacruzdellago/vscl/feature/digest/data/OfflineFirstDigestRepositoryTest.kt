package ar.gob.santacruzdellago.vscl.feature.digest.data

import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeOrdinanceDao
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeSyncMetadataDao
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestQuery
import ar.gob.santacruzdellago.vscl.feature.digest.domain.OrdinanceWarning
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstDigestRepositoryTest {

    private val json = """
        {"version":"2026-12-14","items":[
          {"id":"ord-490-2026","number":490,"year":2026,"title":"AUTORIZACIÓN AL D.E.M. A INSTALAR REDUCTORES",
           "url":"https://drive.google.com/file/d/1/view"},
          {"id":"ord-470-2026","number":470,"year":2026,"title":"AUTORIZACION AL D.E.M PARA LA VENTA DE BIENES",
           "url":"https://drive.google.com/file/d/2/view","labeledYear":2020,"warnings":["YEAR_MISMATCH"]},
          {"id":"ord-192bis-2018","number":192,"suffix":"BIS","year":2018,"title":"ENTREGASE EN COMODATO",
           "url":null,"warnings":["BROKEN_LINK","NUEVA_ADVERTENCIA"]},
          {"id":"ord-470-2020","number":470,"year":2020,"title":"PODA DE ARBOLES","url":"https://drive.google.com/file/d/3/view"}
        ]}
    """.trimIndent()

    private val ordinanceDao = FakeOrdinanceDao()
    private val syncDao = FakeSyncMetadataDao()
    private val repository = NetworkConfig(dataBaseUrl = "https://example.org/").let { config ->
        OfflineFirstDigestRepository(
            ConditionalJsonFetcher(HttpClientFactory.create(MockEngine { respond(json) }, config), config),
            ordinanceDao,
            syncDao,
            Clock.systemUTC(),
        )
    }

    @Test
    fun `guarda el digesto, la fecha de la version y las advertencias conocidas`() = runTest {
        assertNull(repository.observeUpdatedOn().first())
        assertTrue(repository.refresh().isSuccess)

        assertEquals(LocalDate.of(2026, 12, 14), repository.observeUpdatedOn().first())
        assertEquals(listOf(2026, 2020, 2018), repository.observeYears().first())
        val broken = repository.observe(DigestQuery.ByNumber(192), null).first().single()
        assertEquals(setOf(OrdinanceWarning.BROKEN_LINK), broken.warnings)
        assertNull(broken.url)
    }

    @Test
    fun `busca por palabras, por numero y combina con el anio`() = runTest {
        repository.refresh()

        assertEquals(
            listOf("ord-490-2026", "ord-470-2026"),
            repository.observe(DigestQuery.ByWords(listOf("autorizacion")), null).first().map { it.id },
        )
        assertEquals(
            listOf("ord-470-2026", "ord-470-2020"),
            repository.observe(DigestQuery.ByNumber(470), null).first().map { it.id },
        )
        assertEquals(
            listOf("ord-470-2020"),
            repository.observe(DigestQuery.ByNumber(470, 2020), 2026).first().map { it.id },
        )
        assertEquals(listOf("ord-470-2020"), repository.observe(DigestQuery.All, 2020).first().map { it.id })
        assertEquals(2020, repository.observe(DigestQuery.ByNumber(470, 2026), null).first().single().labeledYear)
    }

    @Test
    fun `la expresion FTS entrecomilla cada prefijo`() {
        assertEquals("\"poda*\" \"or*\"", OfflineFirstDigestRepository.ftsMatch(listOf("poda", "or")))
    }
}
