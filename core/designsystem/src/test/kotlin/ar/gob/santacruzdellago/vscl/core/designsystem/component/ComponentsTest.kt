package ar.gob.santacruzdellago.vscl.core.designsystem.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComponentsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `la severidad siempre se muestra con texto`() {
        compose.setContent {
            VsclTheme {
                androidx.compose.foundation.layout.Column {
                    SeverityLevel.entries.forEach { SeverityBadge(it) }
                }
            }
        }
        listOf("Baja", "Media", "Alta").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `el aviso de datos guardados permite reintentar`() {
        var retries = 0
        compose.setContent {
            VsclTheme { StaleDataNotice(message = "Sin conexión", onRetry = { retries++ }) }
        }
        compose.onNodeWithText("Sin conexión").assertIsDisplayed()
        compose.onNodeWithText("Reintentar").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `sin accion de reintento no muestra el boton`() {
        compose.setContent { VsclTheme { StaleDataNotice(message = "Sin conexión", onRetry = null) } }
        compose.onNodeWithText("Reintentar").assertDoesNotExist()
    }

    @Test
    fun `estado vacio muestra titulo y detalle`() {
        compose.setContent { VsclTheme { EmptyState(title = "Sin resultados", body = "Probá con otra palabra") } }
        compose.onNodeWithText("Sin resultados").assertIsDisplayed()
        compose.onNodeWithText("Probá con otra palabra").assertIsDisplayed()
    }
}
