package ar.gob.santacruzdellago.vscl.feature.tourism.domain

import java.text.Normalizer

/** Búsqueda y filtro por rubro. Sin distinguir mayúsculas ni tildes: “cafeteria” encuentra “Cafetería”. */
object ListingFilter {

    private const val MIN_LISTINGS_PER_CATEGORY = 2
    private val MARKS = Regex("\\p{M}+")

    fun normalize(text: String): String =
        MARKS.replace(Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD), "").trim()

    /**
     * [query] busca en el nombre y en los rubros; [category] se compara por contenido
     * (“Parrilla” incluye “Parrilla restaurante”).
     */
    fun apply(listings: List<Listing>, query: String, category: String?): List<Listing> {
        val q = normalize(query)
        val c = category?.let(::normalize)
        return listings.filter { listing ->
            val categories = listing.categories.map(::normalize)
            val matchesQuery = q.isEmpty() || normalize(listing.name).contains(q) || categories.any { it.contains(q) }
            val matchesCategory = c == null || categories.any { it.contains(c) }
            matchesQuery && matchesCategory
        }
    }

    /**
     * Rubros que vale la pena ofrecer como filtro: los que reúnen al menos dos fichas, de más a menos.
     * Los rubros del sitio son texto libre (“Parrilla”, “Parrilla restaurante”), así que se cuentan por contenido.
     */
    fun categories(listings: List<Listing>): List<String> {
        val normalized = listings.map { listing -> listing.categories.map(::normalize) }
        return listings.flatMap { it.categories }
            .distinctBy(::normalize)
            .map { category -> category to normalized.count { cats -> cats.any { it.contains(normalize(category)) } } }
            .filter { (_, count) -> count >= MIN_LISTINGS_PER_CATEGORY }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { normalize(it.first) })
            .map { it.first }
    }
}
