package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import ar.gob.santacruzdellago.vscl.core.designsystem.external.ExternalActions

/** Lo que la pantalla puede pedir hacia afuera; en tests se reemplaza por lambdas. */
data class ContactActions(
    val onWhatsApp: (String) -> Unit = {},
    val onCall: (String) -> Unit = {},
    val onDirections: (Directions) -> Unit = {},
    val onOpenLink: (String) -> Unit = {},
    val onEmail: (String) -> Unit = {},
) {
    companion object {
        fun from(external: ExternalActions) = ContactActions(
            onWhatsApp = external::whatsapp,
            onCall = external::call,
            onDirections = { directions ->
                when (directions) {
                    is Directions.Link -> external.openMap(directions.url)

                    is Directions.Point -> external.openLocation(
                        directions.latitude,
                        directions.longitude,
                        directions.label,
                    )
                }
            },
            onOpenLink = external::openWeb,
            onEmail = external::email,
        )
    }
}
