package ar.gob.santacruzdellago.vscl.scraper.source

import ar.gob.santacruzdellago.vscl.scraper.Fixtures
import ar.gob.santacruzdellago.vscl.scraper.Scraper
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotPageSourceTest {

    private val dir = File(checkNotNull(javaClass.getResource("/fixtures/home.html")).toURI()).parentFile
    private val source = SnapshotPageSource(dir, Fixtures.BASE_URL)

    @Test
    fun `cada ruta lee su archivo y el inicio es home`() {
        assertEquals(Fixtures.home.title(), source.fetch(Fixtures.BASE_URL).title())
        assertEquals(Fixtures.digest.title(), source.fetch(Fixtures.BASE_URL + "digesto/").title())
    }

    @Test
    fun `una pagina que no esta en la copia falla con su nombre`() {
        val error = assertThrows(IllegalStateException::class.java) { source.fetch(Fixtures.BASE_URL + "otra/") }
        assertTrue(error.message!!.contains("otra.html"))
    }

    @Test
    fun `con la copia del sitio se arma todo lo que publica la app`() {
        val counts = Scraper(PageLocator(Fixtures.BASE_URL, source) { "[]" }).run().meta.counts

        assertEquals(26, counts[Scraper.Files.ACCOMMODATIONS])
        assertEquals(14, counts[Scraper.Files.GASTRONOMY])
        assertTrue(counts.getValue(Scraper.Files.ORDINANCES) > 400)
        assertTrue(counts.getValue(Scraper.Files.NOTICES) > 0)
    }
}
