package ar.gob.santacruzdellago.vscl.feature.map.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MapFilterTest {

    private val all = PlaceKind.entries.toSet()

    @Test
    fun `alterna capas sin dejar el mapa vacio`() {
        val onlyFood = MapFilter.toggle(all, PlaceKind.ACCOMMODATION)
        assertEquals(setOf(PlaceKind.GASTRONOMY), onlyFood)
        assertEquals(onlyFood, MapFilter.toggle(onlyFood, PlaceKind.GASTRONOMY))
        assertEquals(all, MapFilter.toggle(onlyFood, PlaceKind.ACCOMMODATION))
    }

    @Test
    fun `muestra solo las capas visibles`() {
        val rosas = MapPoint("aloj-564", "Rosas del Lago", PlaceKind.ACCOMMODATION, GeoPoint(-31.36, -64.51))
        val grido = MapPoint("gast-861", "Grido", PlaceKind.GASTRONOMY, GeoPoint(-31.37, -64.51), "Heladería")
        assertEquals(listOf(grido), MapFilter.apply(listOf(rosas, grido), setOf(PlaceKind.GASTRONOMY)))
    }
}
