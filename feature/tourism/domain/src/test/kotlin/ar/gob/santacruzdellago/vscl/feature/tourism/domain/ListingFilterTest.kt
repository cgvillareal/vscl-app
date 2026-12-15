package ar.gob.santacruzdellago.vscl.feature.tourism.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ListingFilterTest {

    private fun local(name: String, vararg categories: String) =
        Listing(id = name, type = ListingType.GASTRONOMY, name = name, license = "1", categories = categories.toList())

    private val locales = listOf(
        local("Parrila Daniel", "Restaurante", "Parrilla"),
        local("El Bosque", "Fábrica de alfajores"),
        local("Claptown Resto", "Restaurante", "Bar", "Cafetería"),
        local("El Triángulo", "Alfajores", "Cafetería", "Panadería"),
        local("Parrilla Lucas", "Parrilla restaurante"),
        local("Alma, Café y Delicias", "Panadería"),
    )

    @Test
    fun `busca sin tildes ni mayusculas en nombre y rubro`() {
        assertEquals(listOf("El Triángulo"), ListingFilter.apply(locales, "TRIANGULO", null).map { it.name })
        assertEquals(
            listOf("Claptown Resto", "El Triángulo"),
            ListingFilter.apply(locales, "cafeteria", null).map {
                it.name
            },
        )
        assertEquals(locales, ListingFilter.apply(locales, "  ", null))
    }

    @Test
    fun `el rubro se compara por contenido y se combina con la busqueda`() {
        assertEquals(
            listOf("Parrila Daniel", "Parrilla Lucas"),
            ListingFilter.apply(locales, "", "Parrilla").map { it.name },
        )
        assertEquals(listOf("Parrilla Lucas"), ListingFilter.apply(locales, "lucas", "Parrilla").map { it.name })
    }

    @Test
    fun `ofrece los rubros con al menos dos fichas, de mas a menos`() {
        assertEquals(
            listOf("Restaurante", "Alfajores", "Cafetería", "Panadería", "Parrilla"),
            ListingFilter.categories(locales),
        )
    }
}
