package ar.gob.santacruzdellago.vscl.feature.map.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.map.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapScreenTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    @Test
    fun `filtros, tarjeta del lugar elegido y atribucion de OSM`() {
        val events = mutableListOf<String>()
        val point = MapPoint("gast-237", "Parrila Daniel", PlaceKind.GASTRONOMY, GeoPoint(-31.36, -64.52), "Parrilla")
        compose.setContent {
            VsclTheme {
                MapScreen(
                    state = MapUiState(isLoading = false, points = listOf(point), selected = point),
                    callbacks = MapCallbacks(
                        onToggleKind = { events += "kind:$it" },
                        onDismiss = { events += "cerrar" },
                        onOpenListing = { events += "ficha:$it" },
                    ),
                    map = { Box(it) },
                )
            }
        }
        compose.onNodeWithText("© colaboradores de OpenStreetMap").assertIsDisplayed()
        compose.onNodeWithText("Gastronomía · Parrilla").assertIsDisplayed()
        compose.onNodeWithText("Alojamiento").performClick()
        compose.onNodeWithText("Ver ficha").performClick()
        compose.onNodeWithText("Cerrar").performClick()
        assertEquals(listOf("kind:ACCOMMODATION", "ficha:gast-237", "cerrar"), events)
    }

    @Test
    fun `dibuja el mapa de osmdroid con los marcadores y el lugar elegido`() {
        val point = MapPoint("aloj-564", "Cabañas Rosas del Lago", PlaceKind.ACCOMMODATION, GeoPoint(-31.368, -64.515))
        compose.setContent {
            VsclTheme {
                MapScreen(MapUiState(isLoading = false, points = listOf(point), selected = point), MapCallbacks())
            }
        }
        compose.onNodeWithText("Cabañas Rosas del Lago").assertIsDisplayed()
        compose.onAllNodesWithText("Alojamiento").assertCountEquals(2) // filtro y tarjeta
    }

    @Test
    fun `sin lugares explica como descargarlos`() {
        compose.setContent {
            VsclTheme { MapScreen(MapUiState(isLoading = false), MapCallbacks(), map = { Box(it) }) }
        }
        compose.onNodeWithText("Abrí Turismo", substring = true).assertIsDisplayed()
    }
}
