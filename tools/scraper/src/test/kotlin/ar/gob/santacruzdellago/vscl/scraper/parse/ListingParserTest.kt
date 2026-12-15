package ar.gob.santacruzdellago.vscl.scraper.parse

import ar.gob.santacruzdellago.vscl.scraper.Fixtures
import ar.gob.santacruzdellago.vscl.scraper.model.Listing
import ar.gob.santacruzdellago.vscl.scraper.model.ListingType
import ar.gob.santacruzdellago.vscl.scraper.model.ListingWarning
import ar.gob.santacruzdellago.vscl.scraper.normalize.Cleaners
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ListingParserTest {

    private val accommodations = ListingParser.parse(Fixtures.accommodations, ListingType.ACCOMMODATION)
    private val gastronomy = ListingParser.parse(Fixtures.gastronomy, ListingType.GASTRONOMY)

    private fun List<Listing>.byLicense(license: String) = single { it.license == license }

    @Test
    fun `encuentra las 26 fichas de alojamiento y las 14 de gastronomia`() {
        assertEquals(26, accommodations.size)
        assertEquals(14, gastronomy.size)
        assertEquals(accommodations.size, accommodations.map { it.id }.distinct().size)
    }

    @Test
    fun `arma la ficha del contrato json`() {
        val rosas = accommodations.byLicense("564")
        assertEquals("aloj-564", rosas.id)
        assertEquals("Cabañas Rosas del Lago", rosas.name)
        assertEquals("+5493541610200", rosas.whatsapp)
        assertTrue(rosas.mapsUrl!!.startsWith("https://maps.app.goo.gl/"))
        assertTrue(rosas.imageUrl!!.startsWith("https://santacruzdellago.gob.ar/wp-content/uploads/"))
    }

    @Test
    fun `el telefono de llamada se normaliza sin agregar el 9`() {
        assertEquals("+543541574411", accommodations.byLicense("555").phone)
    }

    @Test
    fun `whatsapp vacio oculta la accion y queda marcado`() {
        val losOlmos = accommodations.byLicense("1044")
        assertEquals("Cabañas Los Olmos", losOlmos.name)
        assertNull(losOlmos.whatsapp)
        assertTrue(ListingWarning.EMPTY_WHATSAPP in losOlmos.warnings)
    }

    @Test
    fun `todos los whatsapp quedan en E164`() {
        (accommodations + gastronomy).mapNotNull { it.whatsapp }.forEach {
            assertTrue(it.matches(Regex("""\+549\d{10}""")), it)
        }
    }

    @Test
    fun `la imagen no disponible se reemplaza por el placeholder de la app`() {
        val withoutImage = accommodations.filter { ListingWarning.MISSING_IMAGE in it.warnings }
        assertEquals(5, withoutImage.size)
        assertTrue(withoutImage.all { it.imageUrl == null })
    }

    @Test
    fun `normaliza nombres y separa rubros`() {
        val daniel = gastronomy.byLicense("237")
        assertEquals("Parrila Daniel", daniel.name)
        assertEquals(listOf("Restaurante", "Parrilla"), daniel.categories)
        assertEquals("El Bosque", gastronomy.byLicense("454").name)
        assertEquals("XL Casa de Comidas", gastronomy.byLicense("1055").name)
        assertEquals(listOf("Alfajores", "Cafetería", "Panadería"), gastronomy.byLicense("1021").categories)
    }

    @Test
    fun `marca el facebook compartido entre Lo del Chavo y El Faro de Carpier`() {
        val flagged = Cleaners.flagSharedSocialLinks(accommodations + gastronomy)
            .filter { ListingWarning.SHARED_SOCIAL_LINK in it.warnings }
            .map { it.name }
        assertTrue("Cabañas Lo del Chavo" in flagged, flagged.toString())
        assertTrue("El Faro de Carpier" in flagged, flagged.toString())
    }
}
