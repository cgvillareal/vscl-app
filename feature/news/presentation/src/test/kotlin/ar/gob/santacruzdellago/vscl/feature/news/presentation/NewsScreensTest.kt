package ar.gob.santacruzdellago.vscl.feature.news.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.news.domain.Attachment
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NewsScreensTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    @Test
    fun `la seccion de inicio abre un aviso y ver todos`() {
        val opened = mutableListOf<String>()
        compose.setContent {
            VsclTheme {
                LatestNoticesContent(
                    state = NewsUiState(
                        false,
                        listOf(NoticeUi("oferta", "Llamado a oferta pública", "Venta de bienes", "junio 2026", true)),
                    ),
                    onOpenNotice = { opened += it },
                    onSeeAll = { opened += "todos" },
                )
            }
        }
        compose.onNodeWithText("junio 2026 · PDF adjunto").assertIsDisplayed()
        compose.onNodeWithText("Llamado a oferta pública").performClick()
        compose.onNodeWithText("Ver todos").performClick()
        assertEquals(listOf("oferta", "todos"), opened)
    }

    @Test
    fun `el detalle abre el pdf`() {
        var opened: Attachment? = null
        val pdf = Attachment("pliego", "https://example.org/a.pdf")
        compose.setContent {
            VsclTheme {
                NoticeDetailScreen(
                    state = NoticeDetailUiState(false, NoticeDetailUi("Aviso", listOf("Texto"), null, listOf(pdf))),
                    onOpenAttachment = { opened = it },
                )
            }
        }
        compose.onNodeWithText("Abrir PDF: pliego").performClick()
        assertEquals(pdf, opened)
    }

    @Test
    fun `aviso despublicado`() {
        compose.setContent { VsclTheme { NoticeDetailScreen(NoticeDetailUiState(false, null, true), {}) } }
        compose.onNodeWithText("Este aviso ya no está publicado.").assertIsDisplayed()
    }
}
