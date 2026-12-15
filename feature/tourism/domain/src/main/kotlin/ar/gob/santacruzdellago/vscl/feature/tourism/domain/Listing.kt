package ar.gob.santacruzdellago.vscl.feature.tourism.domain

enum class ListingType { ACCOMMODATION, GASTRONOMY }

data class GeoPoint(val latitude: Double, val longitude: Double)

/** Canales de contacto de una ficha; cada uno es null si el sitio no lo publica (la acción se oculta). */
data class Contact(
    val phone: String? = null,
    val whatsapp: String? = null,
    val mapsUrl: String? = null,
    val instagram: String? = null,
    val facebook: String? = null,
    val website: String? = null,
    val email: String? = null,
)

/** Alojamiento o local gastronómico habilitado por la municipalidad. */
data class Listing(
    val id: String,
    val type: ListingType,
    val name: String,
    val license: String,
    val categories: List<String> = emptyList(),
    val imageUrl: String? = null,
    val contact: Contact = Contact(),
    val location: GeoPoint? = null,
    /** Una red social de la ficha figura también en otra (ej.: Lo del Chavo con el Facebook de El Faro de Carpier). */
    val sharedSocialLink: Boolean = false,
)
