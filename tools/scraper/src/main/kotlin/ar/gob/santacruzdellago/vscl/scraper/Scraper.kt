package ar.gob.santacruzdellago.vscl.scraper

import ar.gob.santacruzdellago.vscl.scraper.model.Dataset
import ar.gob.santacruzdellago.vscl.scraper.model.Listing
import ar.gob.santacruzdellago.vscl.scraper.model.ListingType
import ar.gob.santacruzdellago.vscl.scraper.model.Meta
import ar.gob.santacruzdellago.vscl.scraper.model.Notice
import ar.gob.santacruzdellago.vscl.scraper.model.Ordinance
import ar.gob.santacruzdellago.vscl.scraper.normalize.Cleaners
import ar.gob.santacruzdellago.vscl.scraper.parse.ListingParser
import ar.gob.santacruzdellago.vscl.scraper.parse.NoticeParser
import ar.gob.santacruzdellago.vscl.scraper.parse.OrdinanceParser
import ar.gob.santacruzdellago.vscl.scraper.source.PageLocator
import java.time.Instant
import java.time.ZoneId

/** Resultado de una corrida, listo para validar y escribir. */
data class ScrapeResult(
    val accommodations: Dataset<Listing>,
    val gastronomy: Dataset<Listing>,
    val ordinances: Dataset<Ordinance>,
    val notices: Dataset<Notice>,
    val meta: Meta,
    val unparsedOrdinances: List<String>,
)

class Scraper(
    private val locator: PageLocator,
    private val locateListing: (Listing) -> Listing = { it },
    private val now: () -> Instant = Instant::now,
) {

    fun run(): ScrapeResult {
        val accommodationsPage = locator.locate("donde-alojarse-2026/", "alojarse")
        val gastronomyPage = locator.locate("donde-comer-2/", "comer")
        val digestPage = locator.locate("digesto/", "digesto")
        val homePage = locator.locate("", "inicio")

        val listings = Cleaners.flagSharedSocialLinks(
            Cleaners.uniqueIds(ListingParser.parse(accommodationsPage, ListingType.ACCOMMODATION)) +
                Cleaners.uniqueIds(ListingParser.parse(gastronomyPage, ListingType.GASTRONOMY)),
        ).map(locateListing)
        val (rows, unparsed) = OrdinanceParser.parse(digestPage)
        val ordinances = Cleaners.ordinances(rows)

        val instant = now()
        val version = instant.atZone(ARGENTINA).toLocalDate().toString()
        val accommodations = Dataset(version, listings.filter { it.type == ListingType.ACCOMMODATION })
        val gastronomy = Dataset(version, listings.filter { it.type == ListingType.GASTRONOMY })
        val digest = Dataset(version, ordinances)
        val notices = Dataset(version, NoticeParser.parse(homePage))
        return ScrapeResult(
            accommodations = accommodations,
            gastronomy = gastronomy,
            ordinances = digest,
            notices = notices,
            meta = Meta(
                version = version,
                generatedAt = instant.toString(),
                counts = mapOf(
                    Files.ACCOMMODATIONS to accommodations.items.size,
                    Files.GASTRONOMY to gastronomy.items.size,
                    Files.ORDINANCES to digest.items.size,
                    Files.NOTICES to notices.items.size,
                ),
            ),
            unparsedOrdinances = unparsed,
        )
    }

    object Files {
        const val ACCOMMODATIONS = "accommodations.json"
        const val GASTRONOMY = "gastronomy.json"
        const val ORDINANCES = "ordinances.json"
        const val NOTICES = "notices.json"
        const val SERVICES = "services.json"
        const val META = "meta.json"
    }

    private companion object {
        val ARGENTINA: ZoneId = ZoneId.of("America/Argentina/Cordoba")
    }
}
