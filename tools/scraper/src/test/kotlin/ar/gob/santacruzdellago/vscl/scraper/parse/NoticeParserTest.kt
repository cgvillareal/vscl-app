package ar.gob.santacruzdellago.vscl.scraper.parse

import ar.gob.santacruzdellago.vscl.scraper.Fixtures
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NoticeParserTest {

    private val notices = NoticeParser.parse(Fixtures.home)

    @Test
    fun `encuentra los dos avisos de la portada y no el pie de pagina`() {
        assertEquals(
            listOf("llamado-a-oferta-publica", "proyecto-vial-pluvial-barrio-villa-lago-azul"),
            notices.map { it.id },
        )
    }

    @Test
    fun `arma titulo, texto, pdf y mes`() {
        val oferta = notices.first()
        assertEquals("Llamado a oferta publica", oferta.title)
        assertTrue(oferta.body.single().startsWith("En cumplimiento de la Ordenanza N° 470"))
        assertEquals(
            "https://santacruzdellago.gob.ar/wp-content/uploads/2026/06/vscl-llamado-oferta-publica-junio-2026.pdf",
            oferta.attachments.single().url,
        )
        assertEquals("2026-06", oferta.month)
    }

    @Test
    fun `slug sin acentos`() {
        assertEquals("donde-comer", NoticeParser.slug("¿Dónde comer?"))
    }
}
