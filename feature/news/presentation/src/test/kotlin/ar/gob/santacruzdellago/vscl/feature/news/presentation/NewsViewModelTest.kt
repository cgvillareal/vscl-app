package ar.gob.santacruzdellago.vscl.feature.news.presentation

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.news.domain.Attachment
import ar.gob.santacruzdellago.vscl.feature.news.domain.GetLatestNoticesUseCase
import ar.gob.santacruzdellago.vscl.feature.news.domain.Notice
import java.time.YearMonth
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NewsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNewsRepository()
    private val oferta = Notice(
        id = "oferta",
        title = "Llamado a oferta publica",
        body = listOf("x".repeat(200), "Segundo"),
        attachments = listOf(Attachment("pliego", "https://example.org/a.pdf")),
        month = YearMonth.of(2026, 6),
    )
    private val vial = Notice("vial", "Proyecto vial-pluvial", listOf("Se informa a los vecinos"))

    private fun viewModel(limit: Int? = null) = NewsViewModel(GetLatestNoticesUseCase(repository), repository, limit)

    @Test
    fun `mapea los avisos con mes en castellano, recorte y marca de pdf`() = runTest {
        repository.notices.value = listOf(oferta, vial)
        viewModel().uiState.test {
            val (first, second) = expectMostRecentItem().notices
            assertEquals("junio 2026", first.monthLabel)
            assertTrue(first.hasPdf)
            assertTrue(first.preview.endsWith("…") && first.preview.length <= 141)
            assertNull(second.monthLabel)
            assertFalse(second.hasPdf)
        }
    }

    @Test
    fun `inicio pide solo los dos primeros`() = runTest {
        repository.notices.value = listOf(oferta, vial, vial.copy(id = "tercero"))
        viewModel(limit = 2).uiState.test {
            assertEquals(listOf("oferta", "vial"), expectMostRecentItem().notices.map { it.id })
        }
    }

    @Test
    fun `error de red con datos guardados muestra aviso y reintenta`() = runTest {
        repository.notices.value = listOf(vial)
        repository.failNextRefresh = true
        val vm = viewModel()
        vm.uiState.test {
            assertNotNull(expectMostRecentItem().error)
            vm.refresh()
            assertNull(expectMostRecentItem().error)
        }
    }

    @Test
    fun `detalle del aviso y aviso inexistente`() = runTest {
        repository.notices.value = listOf(oferta)
        NoticeDetailViewModel("oferta", repository).uiState.test {
            val state = expectMostRecentItem()
            assertEquals(listOf("pliego"), state.notice?.attachments?.map { it.name })
            assertEquals("junio 2026", state.notice?.monthLabel)
        }
        NoticeDetailViewModel("borrado", repository).uiState.test {
            assertTrue(expectMostRecentItem().notFound)
        }
    }
}
