package ar.gob.santacruzdellago.vscl.feature.services.data

import ar.gob.santacruzdellago.vscl.core.database.entity.ServiceEntity
import ar.gob.santacruzdellago.vscl.feature.services.domain.MunicipalService
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServiceCategory
import kotlinx.serialization.Serializable

/** Ítem de `services.json` (curado a mano en `tools/scraper/data`). */
@Serializable
internal data class ServiceDto(
    val id: String,
    val name: String,
    val category: String,
    val phone: String? = null,
    val whatsapp: String? = null,
    val url: String? = null,
    val address: String? = null,
    val mapsUrl: String? = null,
    val pending: Boolean = false,
)

internal fun ServiceDto.toEntity(position: Int) = ServiceEntity(
    id = id,
    name = name,
    category = category,
    phone = phone,
    whatsapp = whatsapp,
    url = url,
    address = address,
    mapsUrl = mapsUrl,
    pending = pending,
    position = position,
)

internal fun ServiceEntity.toDomain() = MunicipalService(
    id = id,
    name = name,
    // Una categoría nueva en el JSON no rompe versiones viejas de la app.
    category = ServiceCategory.entries.firstOrNull { it.name == category } ?: ServiceCategory.MUNICIPAL,
    phone = phone,
    whatsapp = whatsapp,
    url = url,
    address = address,
    mapsUrl = mapsUrl,
    pending = pending,
)
