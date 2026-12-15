package ar.gob.santacruzdellago.vscl.feature.news.data

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeNoticeDao
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeSyncMetadataDao
import ar.gob.santacruzdellago.vscl.feature.news.domain.Attachment
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import java.time.Clock
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstNewsRepositoryTest {

    private val json = """
        {"version":"2026-12-14","items":[
          {"id":"llamado-a-oferta-publica","title":"Llamado a oferta publica",
           "body":["En cumplimiento de la Ordenanza N° 470…","Segundo párrafo"],
           "attachments":[{"name":"vscl-llamado","url":"https://santacruzdellago.gob.ar/wp-content/uploads/2026/06/x.pdf"}],
           "month":"2026-06"},
          {"id":"sin-fecha","title":"Sin fecha","body":["Texto"],"month":"junio"}
        ]}
    """.trimIndent()

    private val noticeDao = FakeNoticeDao()
    private val syncDao = FakeSyncMetadataDao()

    private fun repository(engine: MockEngine): OfflineFirstNewsRepository {
        val config = NetworkConfig(dataBaseUrl = "https://example.org/")
        return OfflineFirstNewsRepository(
            ConditionalJsonFetcher(HttpClientFactory.create(engine, config), config),
            noticeDao,
            syncDao,
            Clock.systemUTC(),
        )
    }

    @Test
    fun `guarda los avisos y los devuelve con parrafos, adjuntos y mes`() = runTest {
        val repository = repository(MockEngine { respond(json) })
        repository.observeNotices().test {
            assertEquals(emptyList<Any>(), awaitItem())
            assertTrue(repository.refresh().isSuccess)

            val notices = awaitItem()
            val oferta = notices.first()
            assertEquals(2, oferta.body.size)
            assertEquals(
                listOf(Attachment("vscl-llamado", "https://santacruzdellago.gob.ar/wp-content/uploads/2026/06/x.pdf")),
                oferta.attachments,
            )
            assertEquals(YearMonth.of(2026, 6), oferta.month)
            assertNull("un mes mal formado no rompe", notices[1].month)
        }
    }

    @Test
    fun `observa un aviso por id`() = runTest {
        val repository = repository(MockEngine { respond(json) })
        repository.refresh()
        assertEquals("Sin fecha", repository.observeNotice("sin-fecha").first()?.title)
        assertNull(repository.observeNotice("no-existe").first())
    }

    @Test
    fun `sin red devuelve Network`() = runTest {
        val result = repository(MockEngine { throw IOException("sin red") }).refresh()
        assertTrue(result.exceptionOrNull() is AppError.Network)
    }
}
