package ar.gob.santacruzdellago.vscl.scraper.geo

import ar.gob.santacruzdellago.vscl.scraper.model.Listing
import ar.gob.santacruzdellago.vscl.scraper.model.ListingType
import ar.gob.santacruzdellago.vscl.scraper.model.ListingWarning
import java.io.IOException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MapsLocatorTest {

    // Redirección real de https://maps.app.goo.gl/x8pSHNvApwVCUW8g6 (Cabañas Rosas del Lago).
    private val rosas = "https://www.google.com/maps/place/Caba%C3%B1as+Rosas+del+Lago/@-31.3684496,-64.5183483,17z/" +
        "data=!3m1!4b1!4m6!3m5!1s0x942d658e32615d6b:0x8372e70bd84df1cf" +
        "!8m2!3d-31.3684542!4d-64.5157734!16s%2Fg%2F11b6_cd2x3"

    private fun listing(mapsUrl: String?) =
        Listing("aloj-564", "Cabañas Rosas del Lago", ListingType.ACCOMMODATION, "564", mapsUrl = mapsUrl)

    @Test
    fun `prefiere el punto del lugar al centro de la vista`() {
        assertEquals(LatLng(-31.3684542, -64.5157734), MapsLocator.coordinates(rosas))
        assertEquals(LatLng(-31.37, -64.51), MapsLocator.coordinates("https://www.google.com/maps/@-31.37,-64.51,15z"))
        assertEquals(LatLng(-31.36, -64.52), MapsLocator.coordinates("https://maps.google.com/?q=-31.36,-64.52"))
    }

    @Test
    fun `descarta coordenadas fuera de la zona o ausentes`() {
        assertNull(MapsLocator.coordinates("https://www.google.com/maps/@-34.6037,-58.3816,15z")) // Buenos Aires
        assertNull(MapsLocator.coordinates("https://www.google.com/maps/place/Algo"))
    }

    @Test
    fun `sigue la redireccion del enlace corto una sola vez`() {
        val asked = mutableListOf<String>()
        var pauses = 0
        val locator = MapsLocator({
            asked += it
            rosas
        }) { pauses++ }

        val located = locator.locate(listing("https://maps.app.goo.gl/x8pSHNvApwVCUW8g6"))

        assertEquals(-31.3684542, located.lat)
        assertEquals(-64.5157734, located.lng)
        assertEquals(listOf("https://maps.app.goo.gl/x8pSHNvApwVCUW8g6"), asked)
        assertEquals(1, pauses)
        assertEquals(emptyList<ListingWarning>(), located.warnings)
    }

    @Test
    fun `sin enlace no consulta y sin coordenadas marca la ficha`() {
        val locator = MapsLocator({ error("no debería consultar") })
        assertEquals(listing(null), locator.locate(listing(null)))

        val failing = MapsLocator({ throw IOException("timeout") })
        val unresolved = failing.locate(listing("https://maps.app.goo.gl/roto"))
        assertNull(unresolved.lat)
        assertEquals(listOf(ListingWarning.UNRESOLVED_LOCATION), unresolved.warnings)
    }
}
