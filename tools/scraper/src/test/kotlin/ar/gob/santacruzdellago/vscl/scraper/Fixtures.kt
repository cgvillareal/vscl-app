package ar.gob.santacruzdellago.vscl.scraper

import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** HTML real del sitio guardado el 2026-12-14 (src/test/resources/fixtures). */
object Fixtures {
    const val BASE_URL = "https://santacruzdellago.gob.ar/"

    fun page(name: String): Document {
        val html = checkNotNull(javaClass.getResource("/fixtures/$name.html")) { "Falta el fixture $name" }.readText()
        return Jsoup.parse(html, "$BASE_URL$name/")
    }

    val accommodations: Document get() = page("donde-alojarse-2026")
    val gastronomy: Document get() = page("donde-comer-2")
    val digest: Document get() = page("digesto")
}
