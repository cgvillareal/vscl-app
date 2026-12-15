package ar.gob.santacruzdellago.vscl.scraper.source

import org.jsoup.HttpStatusException
import org.jsoup.Jsoup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PageLocatorTest {

    private val base = "https://santacruzdellago.gob.ar/"
    private val pages = mapOf(base + "donde-alojarse-2027/" to "<title>Alojamientos</title>")
    private val source = PageSource { url ->
        pages[url]?.let { Jsoup.parse(it, url) } ?: throw HttpStatusException("404", 404, url)
    }

    @Test
    fun `si el slug cambio busca la pagina por la api de WordPress`() {
        var searched: String? = null
        val locator = PageLocator(base, source) { term ->
            searched = term
            """[{"link":"${base}donde-alojarse-2027/","title":{"rendered":"Dónde alojarse"}}]"""
        }

        val page = locator.locate("donde-alojarse-2026/", "alojarse")

        assertEquals("Alojamientos", page.title())
        assertEquals("alojarse", searched)
    }

    @Test
    fun `si la busqueda no encuentra nada falla con un mensaje claro`() {
        val locator = PageLocator(base, source) { "[]" }
        assertThrows<IllegalStateException> { locator.locate("donde-alojarse-2026/", "alojarse") }
    }

    @Test
    fun `otros errores http no se ocultan`() {
        val failing = PageSource { url -> throw HttpStatusException("500", 500, url) }
        assertThrows<HttpStatusException> { PageLocator(base, failing) { "[]" }.locate("x/", "x") }
    }

    @Test
    fun `arma la url de busqueda`() {
        assertEquals(
            "${base}wp-json/wp/v2/pages?search=d%C3%B3nde+comer&_fields=link,title",
            PageLocator.searchUrl(base, "dónde comer"),
        )
    }
}
