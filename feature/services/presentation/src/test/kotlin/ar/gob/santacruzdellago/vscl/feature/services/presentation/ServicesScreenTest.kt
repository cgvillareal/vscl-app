package ar.gob.santacruzdellago.vscl.feature.services.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServiceCategory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServicesScreenTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    private val state = ServicesUiState(
        isLoading = false,
        sections = listOf(
            ServiceSectionUi(
                ServiceCategory.MUNICIPAL,
                listOf(
                    ServiceUi(
                        "municipalidad",
                        "Municipalidad",
                        "+543541684159",
                        "+5493541684159",
                        null,
                        null,
                        null,
                        false,
                    ),
                    ServiceUi("guardia-urbana", "Guardia Urbana", null, null, null, null, null, true),
                ),
            ),
        ),
    )

    @Test
    fun `llamar y whatsapp disparan la accion con el numero`() {
        val calls = mutableListOf<String>()
        compose.setContent {
            VsclTheme {
                ServicesScreen(
                    state = state,
                    focusId = null,
                    actions = ServiceActions(onCall = { calls += "tel:$it" }, onWhatsApp = { calls += "wa:$it" }),
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("Llamar +543541684159").performClick()
        compose.onNodeWithText("WhatsApp").performClick()
        assertEquals(listOf("tel:+543541684159", "wa:+5493541684159"), calls)
    }

    @Test
    fun `los servicios pendientes lo avisan`() {
        compose.setContent { VsclTheme { ServicesScreen(state, "guardia-urbana", ServiceActions(), {}) } }
        compose.onNodeWithText("Guardia Urbana").assertIsDisplayed()
        compose.onNodeWithText("Teléfono a confirmar con la municipalidad").assertIsDisplayed()
    }

    @Test
    fun `al final ofrece tus datos y privacidad cuando la app lo conecta`() {
        var opened = 0
        compose.setContent {
            VsclTheme { ServicesScreen(state, null, ServiceActions(), {}, onOpenMyData = { opened++ }) }
        }
        compose.onNodeWithText("Tus datos y cómo borrarlos").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `sin la conexion de la app no aparece`() {
        compose.setContent { VsclTheme { ServicesScreen(state, null, ServiceActions(), {}) } }
        compose.onNodeWithText("Tus datos y cómo borrarlos").assertDoesNotExist()
    }
}
