package ar.gob.santacruzdellago.vscl.scraper.parse

import ar.gob.santacruzdellago.vscl.scraper.Fixtures
import ar.gob.santacruzdellago.vscl.scraper.model.OrdinanceWarning
import ar.gob.santacruzdellago.vscl.scraper.normalize.Cleaners
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OrdinanceParserTest {

    private val parsed = OrdinanceParser.parse(Fixtures.digest)
    private val rows = parsed.first
    private val ordinances = Cleaners.ordinances(rows)

    @Test
    fun `reconoce todos los items del digesto`() {
        assertEquals(emptyList<String>(), parsed.second)
        assertEquals((2012..2026).toSet(), rows.map { it.sectionYear }.toSet())
    }

    @Test
    fun `deduplica la ORD 238-2019 repetida 7 veces y la 221-2019 repetida 2`() {
        assertEquals(7, rows.count { it.number == 238 && it.sectionYear == 2019 })
        assertEquals(1, ordinances.count { it.number == 238 && it.year == 2019 })
        assertEquals(2, rows.count { it.number == 221 && it.sectionYear == 2019 })
        assertEquals(1, ordinances.count { it.number == 221 && it.year == 2019 })
        assertEquals(ordinances.size, ordinances.map { it.id }.distinct().size)
    }

    @Test
    fun `toma el anio de la seccion y marca el rotulo equivocado`() {
        val ord470 = ordinances.single { it.number == 470 }
        assertEquals(2026, ord470.year)
        assertEquals(2020, ord470.labeledYear)
        assertTrue(OrdinanceWarning.YEAR_MISMATCH in ord470.warnings)

        val ord145 = ordinances.single { it.number == 145 }
        assertEquals(2016, ord145.year)
        assertEquals(2026, ord145.labeledYear)
    }

    @Test
    fun `marca las ordenanzas que comparten archivo`() {
        val shared = ordinances.filter { OrdinanceWarning.SHARED_FILE in it.warnings && it.year == 2012 }
        assertTrue(shared.any { it.number == 2 } && shared.any { it.number == 3 }, shared.toString())
    }

    @Test
    fun `el titulo no repite el numero y los enlaces van a Drive`() {
        val ord483 = ordinances.single { it.number == 483 && it.year == 2026 }
        assertTrue(!ord483.title.startsWith("ORD"), ord483.title)
        assertTrue(ordinances.mapNotNull { it.url }.all { it.startsWith("https://") })
    }

    @Test
    fun `los enlaces rotos quedan sin url y marcados`() {
        val broken = ordinances.filter { OrdinanceWarning.BROKEN_LINK in it.warnings }
        assertEquals(setOf(192 to 2018, 184 to 2018), broken.map { it.number to it.year }.toSet())
        assertTrue(broken.all { it.url == null })
        val bis = broken.single { it.number == 192 }
        assertEquals("BIS", bis.suffix)
        assertEquals("ord-192bis-2018", bis.id)
        assertTrue(bis.title.startsWith("ENTREGASE"), bis.title)
    }
}
