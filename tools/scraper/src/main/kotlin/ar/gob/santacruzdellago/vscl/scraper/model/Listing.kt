package ar.gob.santacruzdellago.vscl.scraper.model

import kotlinx.serialization.Serializable

@Serializable
enum class ListingType { ACCOMMODATION, GASTRONOMY }

/** Observaciones sobre datos de origen dudosos; la app decide cómo mostrarlas. */
@Serializable
enum class ListingWarning {
    /** El enlace de WhatsApp estaba vacío (`wa.me/`): la acción se oculta. */
    EMPTY_WHATSAPP,

    /** El número de WhatsApp no se pudo llevar a E.164. */
    INVALID_WHATSAPP,

    /** Una red social aparece en más de una ficha (ej.: Lo del Chavo con el Facebook de El Faro de Carpier). */
    SHARED_SOCIAL_LINK,

    /** La ficha usa la imagen “no disponible” del sitio. */
    MISSING_IMAGE,

    /** Tiene enlace de mapa pero no se pudieron obtener coordenadas: no aparece en el mapa. */
    UNRESOLVED_LOCATION,
}

/** Ficha de alojamiento o gastronomía, tal como la consume la app (contrato JSON v1). */
@Serializable
data class Listing(
    val id: String,
    val name: String,
    val type: ListingType,
    val license: String,
    val categories: List<String> = emptyList(),
    val imageUrl: String? = null,
    val phone: String? = null,
    val whatsapp: String? = null,
    val mapsUrl: String? = null,
    val instagram: String? = null,
    val facebook: String? = null,
    val website: String? = null,
    val email: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val warnings: List<ListingWarning> = emptyList(),
)
