package ar.gob.santacruzdellago.vscl.feature.services.presentation

import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.feature.services.domain.MunicipalService
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServiceCategory

data class ServicesUiState(
    val isLoading: Boolean = true,
    val sections: List<ServiceSectionUi> = emptyList(),
    val error: UiText? = null,
)

data class ServiceSectionUi(val category: ServiceCategory, val items: List<ServiceUi>)

/** Solo las acciones que se pueden hacer: si falta el dato, el botón no aparece. */
data class ServiceUi(
    val id: String,
    val name: String,
    val phone: String?,
    val whatsapp: String?,
    val url: String?,
    val mapsUrl: String?,
    val address: String?,
    val pending: Boolean,
)

internal fun MunicipalService.toUi() = ServiceUi(
    id = id,
    name = name,
    phone = phone.takeUnless { pending },
    whatsapp = whatsapp.takeUnless { pending },
    url = url.takeUnless { pending },
    mapsUrl = mapsUrl,
    address = address,
    pending = pending,
)
