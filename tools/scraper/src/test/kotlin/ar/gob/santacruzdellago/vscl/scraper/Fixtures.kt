package ar.gob.santacruzdellago.vscl.scraper

import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** HTML real del sitio guardado el 2026-12-14 (src/test/resources/fixtures). */
object Fixtures {
    const val BASE_URL = "https://santacruzdellago.gob.ar/"

    /** `""` es la portada (fixture `home.html`). */
    fun page(name: String): Document {
        val file = name.ifEmpty { "home" }
        val html = checkNotNull(javaClass.getResource("/fixtures/$file.html")) { "Falta el fixture $file" }.readText()
        return Jsoup.parse(html, if (name.isEmpty()) BASE_URL else "$BASE_URL$name/")
    }

    val accommodations: Document get() = page("donde-alojarse-2026")
    val gastronomy: Document get() = page("donde-comer-2")
    val digest: Document get() = page("digesto")
    val home: Document get() = page("")
}
