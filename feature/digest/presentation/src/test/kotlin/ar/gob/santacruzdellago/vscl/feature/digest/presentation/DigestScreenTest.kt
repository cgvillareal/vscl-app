package ar.gob.santacruzdellago.vscl.feature.digest.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.digest.domain.OrdinanceWarning
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DigestScreenTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    @Test
    fun `filas con pdf, sin pdf y advertencias en texto`() {
        val events = mutableListOf<String>()
        compose.setContent {
            VsclTheme {
                DigestScreen(
                    state = DigestUiState(
                        isLoading = false,
                        years = listOf(2026, 2018),
                        items = listOf(
                            OrdinanceUi(
                                "a",
                                "ORD 470-2026",
                                "Venta de bienes",
                                "https://d/2",
                                setOf(OrdinanceWarning.YEAR_MISMATCH),
                                2020,
                            ),
                            OrdinanceUi(
                                "b",
                                "ORD 192 BIS-2018",
                                "Comodato",
                                null,
                                setOf(OrdinanceWarning.BROKEN_LINK),
                                null,
                            ),
                            OrdinanceUi(
                                "c",
                                "ORD 205-2018",
                                "Código de edificación",
                                "https://d/3",
                                setOf(OrdinanceWarning.SHARED_FILE),
                                null,
                            ),
                        ),
                        updatedOn = LocalDate.of(2026, 12, 14),
                    ),
                    callbacks = DigestCallbacks(
                        onQueryChange = { events += "q:$it" },
                        onYearSelect = { events += "year:$it" },
                        onOpenPdf = { events += "pdf:$it" },
                    ),
                )
            }
        }
        compose.onNodeWithText("3 ordenanzas · actualizado 14/12").assertIsDisplayed()
        compose.onNodeWithText("Año corregido: el título dice 2020", substring = true).assertIsDisplayed()
        compose.onNodeWithText("no tiene un enlace válido", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Sin PDF").assertIsDisplayed()

        compose.onNodeWithText("Buscar", substring = true).performTextInput("poda")
        compose.onNodeWithText("2018").performClick()
        compose.onNodeWithText("Todos").performClick()
        compose.onNodeWithText("Venta de bienes").performClick()
        compose.onNodeWithText("Comodato").performClick() // sin enlace: no hace nada

        assertEquals(listOf("q:poda", "year:2018", "year:null", "pdf:https://d/2"), events)

        // La tercera fila queda fuera de la vista: la lista la compone al desplazarse.
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("el mismo archivo", substring = true))
        compose.onNodeWithText("el mismo archivo", substring = true).assertIsDisplayed()
    }

    @Test
    fun `sin resultados sugiere como buscar`() {
        compose.setContent {
            VsclTheme { DigestScreen(DigestUiState(isLoading = false, query = "taxis"), DigestCallbacks()) }
        }
        compose.onNodeWithText("No encontramos ordenanzas").assertIsDisplayed()
        compose.onNodeWithText("470-2026", substring = true).assertIsDisplayed()
    }
}
