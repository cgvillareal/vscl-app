package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TourismScreensTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    private val events = mutableListOf<String>()
    private val contact = ContactActions(
        onWhatsApp = { events += "wa:$it" },
        onCall = { events += "tel:$it" },
        onDirections = { events += "map:$it" },
        onOpenLink = { events += "web:$it" },
        onEmail = { events += "mail:$it" },
    )

    @Test
    fun `lista con filtros y acciones solo cuando hay dato`() {
        compose.setContent {
            VsclTheme {
                TourismScreen(
                    state = TourismUiState(
                        isLoading = false,
                        tab = ListingType.GASTRONOMY,
                        accommodationCount = 26,
                        gastronomyCount = 14,
                        categories = listOf("Parrilla"),
                        items = listOf(
                            ListingUi(
                                "gast-237",
                                "Parrila Daniel",
                                "237",
                                "Restaurante · Parrilla",
                                null,
                                "+549",
                                null,
                                null,
                            ),
                        ),
                    ),
                    callbacks = TourismCallbacks(
                        onTabChange = { events += "tab:$it" },
                        onQueryChange = { events += "q:$it" },
                        onCategoryToggle = { events += "cat:$it" },
                        onOpenListing = { events += "open:$it" },
                        onOpenMap = { events += "mapa" },
                        contact = contact,
                    ),
                )
            }
        }
        compose.onNodeWithText("Hab. municipal N° 237").assertIsDisplayed()
        compose.onNodeWithText("Llamar").assertDoesNotExist()
        compose.onNodeWithText("Cómo llegar").assertDoesNotExist()

        compose.onNodeWithText("Alojamiento 26").performClick()
        compose.onNodeWithText("Parrilla").performClick()
        compose.onNodeWithText("Mapa").performClick()
        compose.onNodeWithText("Buscar alojamiento o comida").performTextInput("daniel")
        compose.onNodeWithText("WhatsApp").performClick()
        compose.onNodeWithText("Parrila Daniel").performClick()

        assertEquals(
            listOf("tab:ACCOMMODATION", "cat:Parrilla", "mapa", "q:daniel", "wa:+549", "open:gast-237"),
            events,
        )
    }

    @Test
    fun `detalle con todas las acciones y el aviso de red compartida`() {
        val directions = Directions.Point(-31.37, -64.52, "Duplex")
        compose.setContent {
            VsclTheme {
                ListingDetailScreen(
                    state = ListingDetailUiState(
                        isLoading = false,
                        listing = ListingDetailUi(
                            id = "aloj-989",
                            name = "Cabañas Lo del Chavo",
                            license = "989",
                            categories = "",
                            imageUrl = null,
                            whatsapp = null,
                            phone = "+543541",
                            email = "a@b.c",
                            directions = directions,
                            links = listOf(ExternalLink(ExternalLink.Kind.FACEBOOK, "https://facebook.com/faro")),
                            onMap = true,
                            sharedSocialLink = true,
                        ),
                    ),
                    actions = contact,
                    onShowOnMap = { events += "enmapa:$it" },
                )
            }
        }
        compose.onNodeWithText("WhatsApp").assertDoesNotExist()
        compose.onNodeWithText("Llamar").performClick()
        compose.onNodeWithText("Cómo llegar").performClick()
        compose.onNodeWithText("Ver en el mapa").performClick()
        compose.onNodeWithText("Facebook").performClick()
        compose.onNodeWithText("Escribir a a@b.c").performClick()
        compose.onNodeWithText("puede no corresponder", substring = true).assertExists()

        assertEquals(
            listOf("tel:+543541", "map:$directions", "enmapa:aloj-989", "web:https://facebook.com/faro", "mail:a@b.c"),
            events,
        )
    }

    @Test
    fun `ficha despublicada`() {
        compose.setContent { VsclTheme { ListingDetailScreen(ListingDetailUiState(false, null, true), contact, {}) } }
        compose.onNodeWithText("Esta ficha ya no está publicada.").assertIsDisplayed()
    }
}
