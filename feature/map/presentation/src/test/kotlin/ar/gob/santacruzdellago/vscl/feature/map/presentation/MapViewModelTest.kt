package ar.gob.santacruzdellago.vscl.feature.map.presentation

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.map.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapRepository
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class MapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val rosas =
        MapPoint("aloj-564", "Cabañas Rosas del Lago", PlaceKind.ACCOMMODATION, GeoPoint(-31.368, -64.515))
    private val parrilla =
        MapPoint("gast-237", "Parrila Daniel", PlaceKind.GASTRONOMY, GeoPoint(-31.362, -64.525), "Parrilla")
    private val repository = object : MapRepository {
        override fun observePoints(): Flow<List<MapPoint>> = flowOf(listOf(rosas, parrilla))
    }

    @Test
    fun `abre con el lugar pedido seleccionado`() = runTest {
        MapViewModel("gast-237", repository).uiState.test {
            val state = expectMostRecentItem()
            assertEquals(2, state.points.size)
            assertEquals(parrilla, state.selected)
        }
    }

    @Test
    fun `filtra por tipo sin dejar el mapa sin capas y deselecciona lo oculto`() = runTest {
        val vm = MapViewModel(null, repository)
        vm.uiState.test {
            vm.onSelect("aloj-564")
            assertEquals(rosas, expectMostRecentItem().selected)

            vm.onToggleKind(PlaceKind.ACCOMMODATION)
            val onlyFood = expectMostRecentItem()
            assertEquals(listOf(parrilla), onlyFood.points)
            assertNull(onlyFood.selected)

            vm.onToggleKind(PlaceKind.GASTRONOMY) // es el único visible: no se oculta
            expectNoEvents()
            assertEquals(setOf(PlaceKind.GASTRONOMY), vm.uiState.value.visibleKinds)

            vm.onToggleKind(PlaceKind.ACCOMMODATION)
            vm.onSelect("gast-237")
            vm.onDismiss()
            val state = expectMostRecentItem()
            assertEquals(2, state.points.size)
            assertNull(state.selected)
        }
    }
}
