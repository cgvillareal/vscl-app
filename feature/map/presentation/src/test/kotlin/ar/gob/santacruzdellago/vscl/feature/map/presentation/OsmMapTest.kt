package ar.gob.santacruzdellago.vscl.feature.map.presentation

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.feature.map.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory

@RunWith(AndroidJUnit4::class)
class OsmMapTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `el mapa se identifica y cachea los tiles dentro de la app`() {
        val view = createMapView(app)

        assertEquals(app.packageName, Configuration.getInstance().userAgentValue)
        assertTrue(Configuration.getInstance().osmdroidTileCache.path.startsWith(app.cacheDir.path))
        assertEquals(TileSourceFactory.MAPNIK, view.tileProvider.tileSource)
    }

    @Test
    fun `el marcador avisa que lugar se toco`() {
        val view = createMapView(app)
        val selected = mutableListOf<String>()
        val point = MapPoint("gast-237", "Parrila Daniel", PlaceKind.GASTRONOMY, GeoPoint(-31.36, -64.52))

        val marker = marker(view, point, Color.Green) { selected += it }

        assertTrue(SelectOnClick(point.id) { selected += it }.onMarkerClick(marker, view))
        assertEquals(listOf("gast-237"), selected)
        assertEquals("Parrila Daniel", marker.title)
        assertEquals(-31.36, marker.position.latitude, 0.0)
        assertNotNull(marker.icon)
    }
}
