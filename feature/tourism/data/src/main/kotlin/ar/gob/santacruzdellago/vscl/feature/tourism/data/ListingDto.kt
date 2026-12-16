package ar.gob.santacruzdellago.vscl.feature.tourism.data

import ar.gob.santacruzdellago.vscl.core.database.entity.ListingEntity
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Contact
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Listing
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import kotlinx.serialization.Serializable

/** Ítem de `accommodations.json` / `gastronomy.json` (contrato v1 de `tools/scraper`). */
@Serializable
internal data class ListingDto(
    val id: String,
    val name: String,
    val type: String,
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
    val warnings: List<String> = emptyList(),
)

internal const val SHARED_SOCIAL_LINK = "SHARED_SOCIAL_LINK"
private const val SEPARATOR = ListingEntity.SEPARATOR

/** El tipo lo fija el archivo de origen, no la ficha: así un JSON mal armado no mezcla secciones. */
internal fun ListingDto.toEntity(type: ListingType, position: Int) = ListingEntity(
    id = id,
    type = type.name,
    name = name,
    license = license,
    categories = categories.joinToString(SEPARATOR),
    imageUrl = imageUrl,
    phone = phone,
    whatsapp = whatsapp,
    mapsUrl = mapsUrl,
    instagram = instagram,
    facebook = facebook,
    website = website,
    email = email,
    lat = lat,
    lng = lng,
    warnings = warnings.joinToString(SEPARATOR),
    position = position,
)

internal fun ListingEntity.toDomain() = Listing(
    id = id,
    type = ListingType.entries.firstOrNull { it.name == type } ?: ListingType.ACCOMMODATION,
    name = name,
    license = license,
    categories = categories.split(SEPARATOR).filter(String::isNotBlank),
    imageUrl = imageUrl,
    contact = Contact(phone, whatsapp, mapsUrl, instagram, facebook, website, email),
    location = lat?.let { latitude -> lng?.let { longitude -> GeoPoint(latitude, longitude) } },
    sharedSocialLink = SHARED_SOCIAL_LINK in warnings.split(SEPARATOR),
)
