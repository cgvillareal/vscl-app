package ar.gob.santacruzdellago.vscl.feature.claims.admin

import androidx.annotation.StringRes
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionError
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionRejected
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.PhotoKind
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffRole
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityLevel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun ClaimSeverity.toLevel(): SeverityLevel = when (this) {
    ClaimSeverity.BAJA -> SeverityLevel.Baja
    ClaimSeverity.MEDIA -> SeverityLevel.Media
    ClaimSeverity.ALTA -> SeverityLevel.Alta
}

/** Nombre en minúscula para usar dentro de una frase (“Confirmar alta”). */
internal fun ClaimSeverity.word(): String = name.lowercase()

@StringRes
internal fun StaffRole.labelRes(): Int = when (this) {
    StaffRole.AGENTE -> R.string.feature_claims_admin_role_agente
    StaffRole.SUPERVISOR -> R.string.feature_claims_admin_role_supervisor
    StaffRole.MESA_ENTRADAS -> R.string.feature_claims_admin_role_mesa
    StaffRole.ADMIN -> R.string.feature_claims_admin_role_admin
}

@StringRes
internal fun ClaimStatus.labelRes(): Int = when (this) {
    ClaimStatus.RECIBIDO -> R.string.feature_claims_admin_status_recibido
    ClaimStatus.ASIGNADO -> R.string.feature_claims_admin_status_asignado
    ClaimStatus.EN_CURSO -> R.string.feature_claims_admin_status_en_curso
    ClaimStatus.EN_ESPERA -> R.string.feature_claims_admin_status_en_espera
    ClaimStatus.DERIVADO -> R.string.feature_claims_admin_status_derivado
    ClaimStatus.RESUELTO -> R.string.feature_claims_admin_status_resuelto
    ClaimStatus.RECHAZADO -> R.string.feature_claims_admin_status_rechazado
    ClaimStatus.REABIERTO -> R.string.feature_claims_admin_status_reabierto
}

@StringRes
internal fun StaffAction.labelRes(): Int = when (this) {
    StaffAction.CONFIRM_SEVERITY -> R.string.feature_claims_admin_action_confirm
    StaffAction.ADJUST_SEVERITY -> R.string.feature_claims_admin_action_adjust
    StaffAction.ACCEPT -> R.string.feature_claims_admin_action_accept
    StaffAction.TAKE -> R.string.feature_claims_admin_action_take
    StaffAction.RESUME -> R.string.feature_claims_admin_action_resume
    StaffAction.PAUSE -> R.string.feature_claims_admin_action_pause
    StaffAction.DERIVE -> R.string.feature_claims_admin_action_derive
    StaffAction.REJECT -> R.string.feature_claims_admin_action_reject
    StaffAction.RESOLVE -> R.string.feature_claims_admin_action_resolve
    StaffAction.REOPEN -> R.string.feature_claims_admin_action_reopen
    StaffAction.ASSIGN -> R.string.feature_claims_admin_action_assign
    StaffAction.MITIGATE -> R.string.feature_claims_admin_action_mitigate
    StaffAction.NOTE -> R.string.feature_claims_admin_action_note
}

@StringRes
internal fun PhotoKind.labelRes(): Int = when (this) {
    PhotoKind.VECINO -> R.string.feature_claims_admin_photo_vecino
    PhotoKind.MITIGACION -> R.string.feature_claims_admin_photo_mitigacion
    PhotoKind.CIERRE -> R.string.feature_claims_admin_photo_cierre
}

@StringRes
internal fun ActionError.messageRes(): Int = when (this) {
    ActionError.FORBIDDEN -> R.string.feature_claims_admin_error_forbidden
    ActionError.INVALID_TRANSITION -> R.string.feature_claims_admin_error_transition
    ActionError.REASON_REQUIRED -> R.string.feature_claims_admin_error_reason
    ActionError.REOPEN_EXPIRED -> R.string.feature_claims_admin_error_reopen
    ActionError.PHOTO_REQUIRED -> R.string.feature_claims_admin_error_photo
    ActionError.ALREADY_MITIGATED -> R.string.feature_claims_admin_error_mitigated
    ActionError.INVALID_ASSIGNEE -> R.string.feature_claims_admin_error_assignee
    ActionError.SEVERITY_NOT_ALLOWED -> R.string.feature_claims_admin_error_severity
    ActionError.NOT_FOUND -> R.string.feature_claims_admin_error_not_found
    ActionError.UNKNOWN -> R.string.feature_claims_admin_error_unknown
}

/** Rechazos de negocio con su texto; el resto (red, desconocido) con el mensaje general. */
internal fun Throwable.toActionText(): UiText =
    if (this is ActionRejected) UiText.Resource(error.messageRes()) else toUiText()

private val DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
private val ZONE: ZoneId = ZoneId.of("America/Argentina/Cordoba")

internal fun Instant.toLocalText(): String = DATE_TIME.format(atZone(ZONE))
