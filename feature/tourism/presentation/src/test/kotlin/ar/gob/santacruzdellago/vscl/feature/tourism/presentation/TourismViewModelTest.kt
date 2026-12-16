package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Contact
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Listing
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TourismViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeTourismRepository().apply {
        listings.value = listOf(
            Listing(
                id = "aloj-564",
                type = ListingType.ACCOMMODATION,
                name = "Cabañas Rosas del Lago",
                license = "564",
                contact = Contact(whatsapp = "+5493541610200", mapsUrl = "https://maps.app.goo.gl/x8p"),
                location = GeoPoint(-31.36, -64.51),
            ),
            Listing(
                id = "aloj-569",
                type = ListingType.ACCOMMODATION,
                name = "Duplex del Angel",
                license = "569",
                location = GeoPoint(-31.37, -64.52),
            ),
            Listing("aloj-644", ListingType.ACCOMMODATION, "De Las Sierras", "644"),
            Listing("gast-237", ListingType.GASTRONOMY, "Parrila Daniel", "237", listOf("Restaurante", "Parrilla")),
            Listing("gast-1210", ListingType.GASTRONOMY, "Parrilla Lucas", "1210", listOf("Parrilla restaurante")),
            Listing("gast-861", ListingType.GASTRONOMY, "Grido", "861", listOf("Heladería")),
        )
    }

    @Test
    fun `arranca en alojamientos con contadores y acciones solo con dato`() = runTest {
        TourismViewModel(repository).uiState.test {
            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(3, state.accommodationCount)
            assertEquals(3, state.gastronomyCount)
            assertEquals(emptyList<String>(), state.categories)

            val (rosas, duplex, sierras) = state.items
            assertEquals("+5493541610200", rosas.whatsapp)
            assertEquals(Directions.Link("https://maps.app.goo.gl/x8p"), rosas.directions)
            assertEquals(Directions.Point(-31.37, -64.52, "Duplex del Angel"), duplex.directions)
            assertNull(sierras.whatsapp)
            assertNull(sierras.directions)
        }
    }

    @Test
    fun `gastronomia con rubros, busqueda y cambio de pestana que limpia el rubro`() = runTest {
        val vm = TourismViewModel(repository)
        vm.uiState.test {
            vm.onTabChange(ListingType.GASTRONOMY)
            assertEquals(listOf("Parrilla", "Restaurante"), expectMostRecentItem().categories)

            vm.onCategoryToggle("Parrilla")
            assertEquals(listOf("gast-237", "gast-1210"), expectMostRecentItem().items.map { it.id })

            vm.onQueryChange("lucas")
            assertEquals(listOf("gast-1210"), expectMostRecentItem().items.map { it.id })

            vm.onCategoryToggle("Parrilla")
            vm.onQueryChange("")
            assertEquals(3, expectMostRecentItem().items.size)

            vm.onCategoryToggle("Restaurante")
            vm.onTabChange(ListingType.GASTRONOMY)
            assertEquals("Restaurante", expectMostRecentItem().selectedCategory)
            vm.onTabChange(ListingType.ACCOMMODATION)
            assertNull(expectMostRecentItem().selectedCategory)
        }
    }

    @Test
    fun `sin red muestra el aviso y reintenta`() = runTest {
        repository.failNextRefresh = true
        val vm = TourismViewModel(repository)
        vm.uiState.test {
            assertNotNull(expectMostRecentItem().error)
            vm.refresh()
            assertNull(expectMostRecentItem().error)
        }
    }

    @Test
    fun `detalle con redes, mapa y aviso de red compartida`() = runTest {
        repository.listings.value += Listing(
            id = "aloj-989",
            type = ListingType.ACCOMMODATION,
            name = "Cabañas Lo del Chavo",
            license = "989",
            contact = Contact(
                instagram = "https://instagram.com/x",
                facebook = "https://facebook.com/faro",
                email = "a@b.c",
            ),
            sharedSocialLink = true,
        )
        ListingDetailViewModel("aloj-989", repository).uiState.test {
            val detail = expectMostRecentItem().listing!!
            assertEquals(
                listOf(ExternalLink.Kind.INSTAGRAM, ExternalLink.Kind.FACEBOOK),
                detail.links.map { it.kind },
            )
            assertFalse(detail.onMap)
            assertTrue(detail.sharedSocialLink)
            assertEquals("a@b.c", detail.email)
        }
        ListingDetailViewModel("aloj-564", repository).uiState.test {
            assertTrue(expectMostRecentItem().listing!!.onMap)
        }
        ListingDetailViewModel("borrada", repository).uiState.test {
            assertTrue(expectMostRecentItem().notFound)
        }
    }
}
