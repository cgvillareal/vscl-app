package ar.gob.santacruzdellago.vscl.scraper

import ar.gob.santacruzdellago.vscl.scraper.model.Dataset
import ar.gob.santacruzdellago.vscl.scraper.model.Listing
import ar.gob.santacruzdellago.vscl.scraper.source.PageLocator
import ar.gob.santacruzdellago.vscl.scraper.source.PageSource
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScraperTest {

    private val source = PageSource { url -> Fixtures.page(url.removePrefix(Fixtures.BASE_URL).trim('/')) }
    private val scraper = Scraper(
        locator = PageLocator(Fixtures.BASE_URL, source) { "[]" },
        locateListing = { if (it.license == "564") it.copy(lat = -31.3684542, lng = -64.5157734) else it },
        now = { Instant.parse("2026-12-15T02:30:00Z") }, // 23:30 del 14/12 en Córdoba
    )

    @Test
    fun `corrida completa sobre el html guardado`() {
        val result = scraper.run()

        assertEquals("2026-12-14", result.meta.version)
        assertEquals(26, result.meta.counts[Scraper.Files.ACCOMMODATIONS])
        assertEquals(14, result.meta.counts[Scraper.Files.GASTRONOMY])
        assertEquals(2, result.meta.counts[Scraper.Files.NOTICES])
        assertEquals(result.ordinances.items.size, result.meta.counts[Scraper.Files.ORDINANCES])
        assertEquals(emptyList<String>(), result.unparsedOrdinances)
    }

    @Test
    fun `el json publicado respeta el contrato`() {
        val json = Json { encodeDefaults = true }
        val encoded = json.encodeToString(scraper.run().accommodations)
        val decoded = json.decodeFromString<Dataset<Listing>>(encoded)

        val rosas = decoded.items.single { it.license == "564" }
        assertEquals("aloj-564", rosas.id)
        assertEquals(-31.3684542, rosas.lat)
        assertEquals(true, encoded.contains("\"facebook\":null"))
    }
}
