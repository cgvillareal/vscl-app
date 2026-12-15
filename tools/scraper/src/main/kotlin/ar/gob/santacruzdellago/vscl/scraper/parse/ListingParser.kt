package ar.gob.santacruzdellago.vscl.scraper.parse

import ar.gob.santacruzdellago.vscl.scraper.model.Listing
import ar.gob.santacruzdellago.vscl.scraper.model.ListingType
import ar.gob.santacruzdellago.vscl.scraper.model.ListingWarning
import ar.gob.santacruzdellago.vscl.scraper.normalize.Links
import ar.gob.santacruzdellago.vscl.scraper.normalize.Phones
import ar.gob.santacruzdellago.vscl.scraper.normalize.Text
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Extrae las fichas de `/donde-alojarse-2026/` y `/donde-comer-2/`.
 * No depende de ids de Elementor ni del slug: una ficha es el contenedor más cercano
 * a cada encabezado “N° de habilitación municipal”.
 */
object ListingParser {

    private val LICENSE = Regex("""HABILITACI[ÓO]N\D*(\d+)""", RegexOption.IGNORE_CASE)
    private const val HEADING = ".elementor-heading-title"
    private const val NO_IMAGE_MARKER = "no-disponible"

    fun parse(document: Document, type: ListingType): List<Listing> = document.select(HEADING)
        .mapNotNull { heading -> LICENSE.find(heading.text())?.let { heading to it.groupValues[1] } }
        .mapNotNull { (heading, license) ->
            val card = heading.parents().firstOrNull { it.hasClass("e-con") } ?: return@mapNotNull null
            parseCard(card, license, type)
        }

    private fun parseCard(card: Element, license: String, type: ListingType): Listing? {
        val headings = card.select(HEADING)
        val name = headings.firstOrNull { it.tagName() == "h3" }?.text()?.let(Text::titleCase) ?: return null
        val categories = headings
            .filter { it.tagName() != "h3" && LICENSE.find(it.text()) == null }
            .flatMap { it.text().split(Regex("""\s*-\s*""")) }
            .map(Text::sentenceCase)
            .filter(String::isNotEmpty)
        val rawImage = card.selectFirst("img")?.absUrl("src")?.takeIf(String::isNotBlank)
        val links = card.select("a[href]").map { it.attr("href") }.groupBy(Links::kindOf)
        val warnings = mutableListOf<ListingWarning>()

        val whatsappLink = links[Links.Kind.WHATSAPP]?.firstOrNull()
        val whatsapp = whatsappLink?.let(Links::whatsappNumber)?.let { raw ->
            Phones.whatsapp(raw).also { if (it == null) warnings += ListingWarning.INVALID_WHATSAPP }
        }
        if (whatsappLink != null &&
            Links.whatsappNumber(whatsappLink) == null
        ) {
            warnings += ListingWarning.EMPTY_WHATSAPP
        }
        val image = rawImage?.takeUnless { NO_IMAGE_MARKER in it }
        if (rawImage != null && image == null) warnings += ListingWarning.MISSING_IMAGE

        return Listing(
            id = "${type.idPrefix}-$license",
            name = name,
            type = type,
            license = license,
            categories = categories,
            imageUrl = image,
            phone = links[Links.Kind.PHONE]?.firstOrNull()?.substringAfter(':')?.let(Phones::phone),
            whatsapp = whatsapp,
            mapsUrl = links[Links.Kind.MAPS]?.firstOrNull(),
            instagram = links[Links.Kind.INSTAGRAM]?.firstOrNull(),
            facebook = links[Links.Kind.FACEBOOK]?.firstOrNull(),
            website = links[Links.Kind.WEBSITE]?.firstOrNull(),
            email = links[Links.Kind.EMAIL]?.firstOrNull()?.substringAfter(':')?.substringBefore('?'),
            warnings = warnings,
        )
    }

    private val ListingType.idPrefix: String
        get() = when (this) {
            ListingType.ACCOMMODATION -> "aloj"
            ListingType.GASTRONOMY -> "gast"
        }
}
