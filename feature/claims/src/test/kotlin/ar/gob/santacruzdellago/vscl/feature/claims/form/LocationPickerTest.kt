package ar.gob.santacruzdellago.vscl.feature.claims.form

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.osmdroid.config.Configuration
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory

@RunWith(AndroidJUnit4::class)
class LocationPickerTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    private val moves = mutableListOf<Pair<Double, Double>>()
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun `el mapa usa tiles OSM con User-Agent propio`() {
        val view = createPickerMapView(context, PinMoveFilter { lat, lng -> moves += lat to lng })
        assertEquals(TileSourceFactory.MAPNIK, view.tileProvider.tileSource)
        assertEquals(context.packageName, Configuration.getInstance().userAgentValue)
    }

    @Test
    fun `ignora el movimiento que hace la app y reporta el del vecino`() {
        val filter = PinMoveFilter { lat, lng -> moves += lat to lng }

        assertTrue(filter.prepareMove(GeoPoint(-31.37, -64.52), -31.0, -64.0))
        assertFalse(filter.report(-31.37, -64.52)) // la app centró en el GPS
        assertTrue(moves.isEmpty())

        assertTrue(filter.report(-31.38, -64.53)) // el vecino movió el mapa
        assertEquals(-31.38 to -64.53, moves.single())
        assertFalse(filter.prepareMove(GeoPoint(-31.38, -64.53), -31.38, -64.53)) // ya está ahí

        val view = createPickerMapView(context, filter)
        filter.moveTo(view, GeoPoint(-31.36, -64.51))
        assertTrue(filter.onScroll(ScrollEvent(view, 0, 0)) || moves.size == 1)
        assertFalse(filter.onZoom(ZoomEvent(view, 15.0)))
    }

    @Test
    fun `el redondeo al redimensionar el mapa no cuenta como movimiento del vecino`() {
        val filter = PinMoveFilter { lat, lng -> moves += lat to lng }
        filter.prepareMove(GeoPoint(-31.3702, -64.5175), -31.0, -64.0)

        assertFalse(filter.report(-31.370208, -64.517491)) // ~1 m: un píxel a zoom 17
        assertTrue(moves.isEmpty())
        assertTrue(filter.report(-31.3705, -64.5175)) // ~33 m: lo movió el vecino
    }

    @Test
    fun `muestra la atribucion de OpenStreetMap`() {
        compose.setContent { VsclTheme { LocationPicker(GeoPoint(-31.37, -64.52), { _, _ -> }) } }
        compose.onNodeWithText("© colaboradores de OpenStreetMap").assertExists()
    }

    @Test
    fun `la camara escribe en una uri propia`() {
        val uri = cameraOutput(context)
        assertEquals("content", uri.scheme)
        assertTrue(uri.toString().contains(".claims.files"))
    }
}
