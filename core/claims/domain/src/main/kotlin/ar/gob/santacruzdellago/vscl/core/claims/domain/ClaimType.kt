package ar.gob.santacruzdellago.vscl.core.claims.domain

/** Tipo de reclamo tal como lo configura la municipalidad (tabla `claim_types`). */
data class ClaimType(
    val id: Int,
    val code: String,
    val name: String,
    val icon: String? = null,
    val photoRequired: Boolean = false,
    val allowedSeverities: Set<ClaimSeverity> = ClaimSeverity.entries.toSet(),
    /** Frase de ayuda por severidad para este tipo (luminaria: Alta = “cable suelto o columna caída”). */
    val severityHelp: Map<ClaimSeverity, String> = emptyMap(),
    val descriptionHint: String? = null,
    /** Medida inmediata si es Alta (“Señalizar o vallar”). */
    val urgentAction: String? = null,
)

data class GeoPoint(val latitude: Double, val longitude: Double)
