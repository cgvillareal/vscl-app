package ar.gob.santacruzdellago.vscl.scraper.parse

import ar.gob.santacruzdellago.vscl.scraper.model.Attachment
import ar.gob.santacruzdellago.vscl.scraper.model.Notice
import ar.gob.santacruzdellago.vscl.scraper.normalize.Text
import java.net.URI
import java.net.URLDecoder
import java.text.Normalizer
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Avisos de la portada: contenedor con un título (h2) y un bloque de texto,
 * con PDF opcional en el visor pdfjs (`viewer.html?file=/wp-content/uploads/AAAA/MM/x.pdf`).
 */
object NoticeParser {

    private val UPLOAD_MONTH = Regex("""/uploads/(\d{4})/(\d{2})/""")

    fun parse(document: Document): List<Notice> = document.select("h2.elementor-heading-title")
        .mapNotNull { heading ->
            val container = heading.parents().firstOrNull { it.hasClass("e-parent") } ?: return@mapNotNull null
            val paragraphs = container.select(".elementor-widget-text-editor p")
                .map { Text.collapse(it.text()) }
                .filter(String::isNotEmpty)
            if (paragraphs.isEmpty()) return@mapNotNull null
            val title = Text.collapse(heading.text())
            val attachments = container.attachments(document.location())
            Notice(
                id = slug(title),
                title = Text.sentenceCase(title),
                body = paragraphs,
                attachments = attachments,
                month = attachments.firstNotNullOfOrNull { UPLOAD_MONTH.find(it.url) }
                    ?.let { "${it.groupValues[1]}-${it.groupValues[2]}" },
            )
        }

    private fun Element.attachments(baseUri: String): List<Attachment> {
        val fromViewer = select("iframe.pdfjs-viewer[src]").mapNotNull { iframe ->
            val file = URI(iframe.absUrl("src")).rawQuery?.split('&')
                ?.firstOrNull { it.startsWith("file=") }
                ?.substringAfter('=')
                ?.let { URLDecoder.decode(it, Charsets.UTF_8) }
                ?: return@mapNotNull null
            Attachment(
                name = iframe.attr("title").ifBlank {
                    file.substringAfterLast('/')
                },
                url = URI(baseUri).resolve(file).toString(),
            )
        }
        val fromLinks = select("a[href\$=.pdf]").map {
            Attachment(Text.collapse(it.text()).ifBlank { "PDF" }, it.absUrl("href"))
        }
        return (fromViewer + fromLinks).distinctBy { it.url }
    }

    /** “PROYECTO VIAL-PLUVIAL BARRIO VILLA LAGO AZUL” → “proyecto-vial-pluvial-barrio-villa-lago-azul”. */
    internal fun slug(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("""\p{M}+"""), "")
        .lowercase()
        .replace(Regex("""[^a-z0-9]+"""), "-")
        .trim('-')
}
