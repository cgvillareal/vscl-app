package ar.gob.santacruzdellago.vscl.scraper.normalize

import ar.gob.santacruzdellago.vscl.scraper.model.Listing
import ar.gob.santacruzdellago.vscl.scraper.model.ListingWarning
import ar.gob.santacruzdellago.vscl.scraper.model.Ordinance
import ar.gob.santacruzdellago.vscl.scraper.model.OrdinanceWarning
import ar.gob.santacruzdellago.vscl.scraper.parse.RawOrdinance
import java.net.URI

object Cleaners {

    /** Marca las redes sociales que aparecen en más de una ficha (entre alojamientos y gastronomía). */
    fun flagSharedSocialLinks(listings: List<Listing>): List<Listing> {
        val owners = listings
            .flatMap { listing -> listing.socialLinks().map { Links.canonical(it) to listing.id } }
            .groupBy({ it.first }, { it.second })
        val shared = owners.filterValues { it.distinct().size > 1 }.keys
        return listings.map { listing ->
            if (listing.socialLinks().any { Links.canonical(it) in shared }) {
                listing.copy(warnings = (listing.warnings + ListingWarning.SHARED_SOCIAL_LINK).distinct())
            } else {
                listing
            }
        }
    }

    /** Ids únicos aunque dos fichas compartan habilitación: `aloj-564`, `aloj-564-2`. */
    fun uniqueIds(listings: List<Listing>): List<Listing> {
        val seen = mutableMapOf<String, Int>()
        return listings.map { listing ->
            val count = seen.merge(listing.id, 1, Int::plus)!!
            if (count == 1) listing else listing.copy(id = "${listing.id}-$count")
        }
    }

    /**
     * Digesto: deduplica por (número, año, URL), toma el año de la sección, marca años mal rotulados
     * y archivos compartidos. Los anexos (mismo número, otra URL) se conservan con id propio.
     */
    fun ordinances(rows: List<RawOrdinance>): List<Ordinance> {
        val unique = rows.distinctBy { listOf(it.number, it.suffix, it.sectionYear, it.url) }
        val keysByUrl = unique.filter { it.url.isValidUrl() }.groupBy({ it.url }, { it.key })
        val seen = mutableMapOf<String, Int>()
        return unique.map { row ->
            val key = row.key
            val count = seen.merge(key, 1, Int::plus)!!
            val warnings = buildList {
                if (row.labeledYear != null && row.labeledYear != row.sectionYear) add(OrdinanceWarning.YEAR_MISMATCH)
                if (!row.url.isValidUrl()) add(OrdinanceWarning.BROKEN_LINK)
                if (keysByUrl[row.url].orEmpty().distinct().size > 1) add(OrdinanceWarning.SHARED_FILE)
            }
            Ordinance(
                id = "ord-$key" + if (count > 1) "-$count" else "",
                number = row.number,
                suffix = row.suffix,
                year = row.sectionYear,
                title = row.title,
                url = row.url.takeIf { it.isValidUrl() },
                labeledYear = row.labeledYear?.takeIf { it != row.sectionYear },
                warnings = warnings,
            )
        }
    }

    private val RawOrdinance.key: String
        get() = "$number${suffix?.lowercase().orEmpty()}-$sectionYear"

    /** URL http(s) con un host de verdad: descarta enlaces como `http://ORD%20192-2018…`. */
    private fun String.isValidUrl(): Boolean = runCatching { URI(this) }.getOrNull()
        ?.takeIf { it.scheme == "http" || it.scheme == "https" }
        ?.host
        ?.contains('.') == true

    private fun Listing.socialLinks(): List<String> = listOfNotNull(instagram, facebook)
}
