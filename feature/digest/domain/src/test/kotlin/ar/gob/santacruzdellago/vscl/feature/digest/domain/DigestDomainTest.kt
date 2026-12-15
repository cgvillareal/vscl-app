package ar.gob.santacruzdellago.vscl.feature.digest.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DigestDomainTest {

    @Test
    fun `interpreta numeros de ordenanza`() {
        assertEquals(DigestQuery.ByNumber(470), DigestQuery.parse("470"))
        assertEquals(DigestQuery.ByNumber(470, 2026), DigestQuery.parse(" 470-2026 "))
        assertEquals(DigestQuery.ByNumber(470, 2026), DigestQuery.parse("ORD 470/2026"))
        assertEquals(DigestQuery.ByNumber(12), DigestQuery.parse("Ordenanza N° 12"))
    }

    @Test
    fun `interpreta palabras sin signos ni letras sueltas`() {
        assertEquals(DigestQuery.ByWords(listOf("poda", "árboles")), DigestQuery.parse("Poda y ÁRBOLES!"))
        assertEquals(DigestQuery.ByWords(listOf("ley", "10", "562")), DigestQuery.parse("ley 10.562"))
        assertEquals(DigestQuery.All, DigestQuery.parse("  "))
        assertEquals(DigestQuery.All, DigestQuery.parse("\"*-"))
    }

    @Test
    fun `codigo con sufijo`() {
        assertEquals("ORD 470-2026", Ordinance("ord-470-2026", 470, year = 2026, title = "x").code)
        assertEquals("ORD 192 BIS-2018", Ordinance("ord-192bis-2018", 192, "BIS", 2018, "x").code)
    }

    @Test
    fun `titulos en oracion respetando siglas`() {
        assertEquals(
            "Autorización al D.E.M. a instalar reductores de velocidad",
            TitleCase.sentence("AUTORIZACIÓN AL  D.E.M. A INSTALAR REDUCTORES DE VELOCIDAD"),
        )
        assertEquals("Adhierase a la ley 10.562", TitleCase.sentence("ADHIERASE A LA LEY 10.562"))
        assertEquals("", TitleCase.sentence("   "))
    }
}
