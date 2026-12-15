package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus

/**
 * Acciones del detalle (boceto 12). Las mismas reglas valida el servidor; acá sirven para mostrar
 * solo los botones posibles según el rol y el estado.
 */
enum class StaffAction(val target: ClaimStatus? = null, val requiresReason: Boolean = false) {
    /** Confirmar la severidad que eligió el vecino. */
    CONFIRM_SEVERITY,

    /** Cambiarla, con motivo visible para el vecino. */
    ADJUST_SEVERITY(requiresReason = true),

    /** Triage de mesa de entradas o volver a asignar un derivado. */
    ACCEPT(ClaimStatus.ASIGNADO),
    TAKE(ClaimStatus.EN_CURSO),
    RESUME(ClaimStatus.EN_CURSO),
    PAUSE(ClaimStatus.EN_ESPERA, requiresReason = true),
    DERIVE(ClaimStatus.DERIVADO, requiresReason = true),
    REJECT(ClaimStatus.RECHAZADO, requiresReason = true),

    /** Nota obligatoria; foto de cierre opcional. */
    RESOLVE(ClaimStatus.RESUELTO, requiresReason = true),
    REOPEN(ClaimStatus.REABIERTO, requiresReason = true),
    ASSIGN,

    /** “Zona asegurada” con foto, en los de severidad alta. */
    MITIGATE,
    NOTE,
}

/** Estados a los que cada rol puede llevar un reclamo (igual que `change_claim_status`). */
fun StaffRole.allowedTargets(): Set<ClaimStatus> = when (this) {
    StaffRole.AGENTE -> setOf(ClaimStatus.EN_CURSO, ClaimStatus.EN_ESPERA, ClaimStatus.RESUELTO)

    StaffRole.SUPERVISOR -> setOf(
        ClaimStatus.ASIGNADO,
        ClaimStatus.EN_CURSO,
        ClaimStatus.EN_ESPERA,
        ClaimStatus.DERIVADO,
        ClaimStatus.RESUELTO,
        ClaimStatus.RECHAZADO,
    )

    StaffRole.MESA_ENTRADAS -> setOf(ClaimStatus.ASIGNADO, ClaimStatus.DERIVADO, ClaimStatus.RECHAZADO)

    StaffRole.ADMIN -> ClaimStatus.entries.toSet() - ClaimStatus.RECIBIDO
}

/** Acciones posibles para [role] sobre [claim], en el orden en que se muestran. */
fun InboxClaim.availableActions(role: StaffRole): List<StaffAction> =
    StaffAction.entries.filter { isAvailable(it, role) }

private fun InboxClaim.isAvailable(action: StaffAction, role: StaffRole): Boolean = when (action) {
    StaffAction.CONFIRM_SEVERITY, StaffAction.ADJUST_SEVERITY, StaffAction.ASSIGN -> canManage(action, role)
    StaffAction.MITIGATE -> isOpen && severity == ClaimSeverity.ALTA && mitigatedAt == null
    StaffAction.NOTE -> true
    StaffAction.TAKE -> canMove(role, action) && status != ClaimStatus.EN_ESPERA
    StaffAction.RESUME -> canMove(role, action) && status == ClaimStatus.EN_ESPERA
    else -> canMove(role, action)
}

/** Severidad y asignación: supervisor, mesa de entradas o admin, sobre reclamos abiertos. */
private fun InboxClaim.canManage(action: StaffAction, role: StaffRole): Boolean {
    if (role == StaffRole.AGENTE || !isOpen) return false
    return when (action) {
        StaffAction.CONFIRM_SEVERITY -> !severityConfirmed
        StaffAction.ASSIGN -> status != ClaimStatus.RECIBIDO && areaId != null
        else -> true
    }
}

private fun InboxClaim.canMove(role: StaffRole, action: StaffAction): Boolean {
    val target = action.target ?: return false
    return status.canMoveTo(target) && target in role.allowedTargets()
}

/** Errores de negocio que devuelve el servidor (SQLSTATE P0001); la app los muestra con texto. */
enum class ActionError {
    FORBIDDEN,
    INVALID_TRANSITION,
    REASON_REQUIRED,
    REOPEN_EXPIRED,
    PHOTO_REQUIRED,
    ALREADY_MITIGATED,
    INVALID_ASSIGNEE,
    SEVERITY_NOT_ALLOWED,
    NOT_FOUND,
    UNKNOWN,
    ;

    companion object {
        fun of(code: String?): ActionError = entries.find { it.name == code } ?: UNKNOWN
    }
}

/** Falla de una acción rechazada por el servidor por una regla de negocio. */
class ActionRejected(val error: ActionError) : Exception(error.name)
