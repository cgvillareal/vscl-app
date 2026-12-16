package ar.gob.santacruzdellago.vscl.core.claims.domain

/** Estados del reclamo. Las transiciones se validan acá (para mostrar solo acciones válidas) y en el servidor. */
enum class ClaimStatus {
    RECIBIDO,
    ASIGNADO,
    EN_CURSO,
    EN_ESPERA,
    DERIVADO,
    RESUELTO,
    RECHAZADO,
    REABIERTO,
    ;

    fun canMoveTo(target: ClaimStatus): Boolean = target in transitions.getValue(this)

    val isOpen: Boolean get() = this != RESUELTO && this != RECHAZADO

    /** Rechazar, derivar y pausar exigen un motivo que el vecino ve. */
    val requiresReason: Boolean get() = this == RECHAZADO || this == DERIVADO || this == EN_ESPERA

    private companion object {
        val transitions = mapOf(
            RECIBIDO to setOf(ASIGNADO, RECHAZADO),
            ASIGNADO to setOf(EN_CURSO, DERIVADO, RECHAZADO),
            DERIVADO to setOf(ASIGNADO, RESUELTO),
            EN_CURSO to setOf(EN_ESPERA, RESUELTO),
            EN_ESPERA to setOf(EN_CURSO),
            RESUELTO to setOf(REABIERTO),
            REABIERTO to setOf(EN_CURSO),
            RECHAZADO to emptySet(),
        )
    }
}

/** La severidad nunca se muestra solo con color: siempre con su nombre (Baja/Media/Alta). */
enum class ClaimSeverity { BAJA, MEDIA, ALTA }
