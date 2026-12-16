package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Listing
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType

data class TourismUiState(
    val isLoading: Boolean = true,
    val tab: ListingType = ListingType.ACCOMMODATION,
    val query: String = "",
    val accommodationCount: Int = 0,
    val gastronomyCount: Int = 0,
    /** Rubros para filtrar; vacío en alojamientos (el sitio no los clasifica). */
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val items: List<ListingUi> = emptyList(),
    val error: UiText? = null,
)

/** Ficha en la lista. Las acciones son null si falta el dato: la UI las oculta. */
data class ListingUi(
    val id: String,
    val name: String,
    val license: String,
    val categories: String,
    val imageUrl: String?,
    val whatsapp: String?,
    val phone: String?,
    val directions: Directions?,
)

/** “Cómo llegar”: el enlace de Google Maps publicado o, si no hay, el punto en la app de mapas. */
sealed interface Directions {
    data class Link(val url: String) : Directions
    data class Point(val latitude: Double, val longitude: Double, val label: String) : Directions
}

data class ListingDetailUiState(
    val isLoading: Boolean = true,
    val listing: ListingDetailUi? = null,
    val notFound: Boolean = false,
)

data class ListingDetailUi(
    val id: String,
    val name: String,
    val license: String,
    val categories: String,
    val imageUrl: String?,
    val whatsapp: String?,
    val phone: String?,
    val email: String?,
    val directions: Directions?,
    /** Instagram, Facebook y web, en ese orden, solo los que existen. */
    val links: List<ExternalLink>,
    val onMap: Boolean,
    val sharedSocialLink: Boolean,
)

data class ExternalLink(val kind: Kind, val url: String) {
    enum class Kind { INSTAGRAM, FACEBOOK, WEBSITE }
}

internal fun Listing.directions(): Directions? = contact.mapsUrl?.let(Directions::Link)
    ?: location?.let { Directions.Point(it.latitude, it.longitude, name) }

internal fun Listing.toUi() = ListingUi(
    id = id,
    name = name,
    license = license,
    categories = categories.joinToString(" · "),
    imageUrl = imageUrl,
    whatsapp = contact.whatsapp,
    phone = contact.phone,
    directions = directions(),
)

internal fun Listing.toDetailUi() = ListingDetailUi(
    id = id,
    name = name,
    license = license,
    categories = categories.joinToString(" · "),
    imageUrl = imageUrl,
    whatsapp = contact.whatsapp,
    phone = contact.phone,
    email = contact.email,
    directions = directions(),
    links = listOfNotNull(
        contact.instagram?.let { ExternalLink(ExternalLink.Kind.INSTAGRAM, it) },
        contact.facebook?.let { ExternalLink(ExternalLink.Kind.FACEBOOK, it) },
        contact.website?.let { ExternalLink(ExternalLink.Kind.WEBSITE, it) },
    ),
    onMap = location != null,
    sharedSocialLink = sharedSocialLink,
)
