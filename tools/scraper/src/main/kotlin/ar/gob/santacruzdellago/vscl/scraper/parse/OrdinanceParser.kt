package ar.gob.santacruzdellago.vscl.scraper.parse

import ar.gob.santacruzdellago.vscl.scraper.normalize.Text
import org.jsoup.nodes.Document

/** Fila cruda del digesto, antes de deduplicar. */
data class RawOrdinance(
    val sectionYear: Int,
    val number: Int,
    val suffix: String? = null,
    val labeledYear: Int?,
    val title: String,
    val url: String,
)

/**
 * Extrae `/digesto/`: encabezados “ORDENANZAS 2026” seguidos de listas de enlaces a Google Drive.
 * Recorre el documento en orden y asigna cada ítem a la última sección vista.
 */
object OrdinanceParser {

    private val SECTION = Regex("""ORDENANZAS\s+(\d{4})""", RegexOption.IGNORE_CASE)

    // “ORD 470-2020 – Título”, “ORD 463 - Tarifaria 2026”, “ORD 192-2018 BIS …”
    private val ITEM = Regex(
        listOf(
            """^ORD(?:ENANZA)?\.?\s*(?:N[°º]?\s*)?""",
            """(?<number>\d+)\s*""",
            """(?:[-/]\s*(?<year>\d{4}|\d{2})(?!\d))?\s*""",
            """(?:\b(?<suffix>BIS|TER)\b)?\s*""",
            """[-–:]?\s*(?<title>.*)$""",
        ).joinToString(""),
        RegexOption.IGNORE_CASE,
    )
    private const val CENTURY = 2000
    private const val TWO_DIGIT_YEAR_LIMIT = 100

    /** Devuelve las filas reconocidas y los textos que no se pudieron interpretar. */
    fun parse(document: Document): Pair<List<RawOrdinance>, List<String>> {
        val rows = mutableListOf<RawOrdinance>()
        val unparsed = mutableListOf<String>()
        var year: Int? = null
        document.select(".elementor-heading-title, li.elementor-icon-list-item").forEach { element ->
            val section = SECTION.find(element.text())
            if (element.hasClass("elementor-heading-title")) {
                year = section?.groupValues?.get(1)?.toInt()
                return@forEach
            }
            val sectionYear = year ?: return@forEach
            val url = element.selectFirst("a[href]")?.absUrl("href")?.takeIf(String::isNotBlank) ?: return@forEach
            val text = Text.collapse(element.text())
            val match = ITEM.find(text)
            if (match == null) {
                unparsed += text
                return@forEach
            }
            val group = { name: String -> match.groups[name]?.value?.takeIf(String::isNotEmpty) }
            rows += RawOrdinance(
                sectionYear = sectionYear,
                number = group("number")!!.toInt(),
                suffix = group("suffix")?.uppercase(),
                labeledYear = group("year")?.toInt()?.let { if (it < TWO_DIGIT_YEAR_LIMIT) CENTURY + it else it },
                title = group("title") ?: text,
                url = url,
            )
        }
        return rows to unparsed
    }
}
