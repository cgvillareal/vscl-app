package ar.gob.santacruzdellago.vscl.scraper.source

import java.net.URLEncoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.HttpStatusException
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** Origen de páginas HTML. En tests se reemplaza por fixtures guardados. */
fun interface PageSource {
    fun fetch(url: String): Document
}

/** Descarga con Jsoup y User-Agent propio. */
class JsoupPageSource(private val userAgent: String) : PageSource {
    override fun fetch(url: String): Document = Jsoup.connect(url)
        .userAgent(userAgent)
        .timeout(TIMEOUT_MS)
        .get()

    fun fetchText(url: String): String = Jsoup.connect(url)
        .userAgent(userAgent)
        .timeout(TIMEOUT_MS)
        .ignoreContentType(true)
        .execute()
        .body()

    private companion object {
        const val TIMEOUT_MS = 30_000
    }
}

/**
 * Los slugs del sitio son inestables (“donde-alojarse - Copy”, “donde-comer-2”).
 * Si la URL conocida da 404, busca la página por título con la API REST de WordPress.
 */
class PageLocator(
    private val baseUrl: String,
    private val source: PageSource,
    private val searchPages: (query: String) -> String,
) {
    fun locate(knownPath: String, searchTerm: String): Document = try {
        source.fetch(baseUrl + knownPath)
    } catch (e: HttpStatusException) {
        if (e.statusCode != HTTP_NOT_FOUND) throw e
        val link = firstLink(searchPages(searchTerm))
            ?: throw IllegalStateException("No se encontró la página “$searchTerm” (la URL $knownPath dio 404)", e)
        source.fetch(link)
    }

    private fun firstLink(json: String): String? = (Json.parseToJsonElement(json) as? JsonArray)
        ?.firstOrNull()
        ?.jsonObject
        ?.get("link")
        ?.jsonPrimitive
        ?.content

    companion object {
        private const val HTTP_NOT_FOUND = 404

        fun searchUrl(baseUrl: String, term: String): String =
            "${baseUrl}wp-json/wp/v2/pages?search=${URLEncoder.encode(term, Charsets.UTF_8)}&_fields=link,title"
    }
}
