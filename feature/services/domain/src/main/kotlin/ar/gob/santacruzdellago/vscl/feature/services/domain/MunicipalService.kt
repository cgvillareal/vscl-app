package ar.gob.santacruzdellago.vscl.feature.services.domain

/** Grupo en el que se muestra un servicio. El orden del enum es el orden en pantalla. */
enum class ServiceCategory { EMERGENCY, PAYMENTS, MUNICIPAL }

/**
 * Servicio o contacto de `services.json`. `pending` = el dato todavía no está validado
 * con la municipalidad (se muestra el servicio pero sin acciones).
 */
data class MunicipalService(
    val id: String,
    val name: String,
    val category: ServiceCategory,
    val phone: String? = null,
    val whatsapp: String? = null,
    val url: String? = null,
    val address: String? = null,
    val mapsUrl: String? = null,
    val pending: Boolean = false,
)
