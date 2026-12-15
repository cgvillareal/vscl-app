package ar.gob.santacruzdellago.vscl.feature.claims

import androidx.annotation.StringRes
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormError
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.SubmitRejection
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityLevel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** La severidad se muestra con `SeverityBadge`: color y texto. */
internal fun ClaimSeverity.toLevel(): SeverityLevel = when (this) {
    ClaimSeverity.BAJA -> SeverityLevel.Baja
    ClaimSeverity.MEDIA -> SeverityLevel.Media
    ClaimSeverity.ALTA -> SeverityLevel.Alta
}

@StringRes
internal fun ClaimSeverity.helpRes(): Int = when (this) {
    ClaimSeverity.BAJA -> R.string.feature_claims_severity_baja_help
    ClaimSeverity.MEDIA -> R.string.feature_claims_severity_media_help
    ClaimSeverity.ALTA -> R.string.feature_claims_severity_alta_help
}

@StringRes
internal fun ClaimStatus.labelRes(): Int = when (this) {
    ClaimStatus.RECIBIDO -> R.string.feature_claims_status_recibido
    ClaimStatus.ASIGNADO -> R.string.feature_claims_status_asignado
    ClaimStatus.EN_CURSO -> R.string.feature_claims_status_en_curso
    ClaimStatus.EN_ESPERA -> R.string.feature_claims_status_en_espera
    ClaimStatus.DERIVADO -> R.string.feature_claims_status_derivado
    ClaimStatus.RESUELTO -> R.string.feature_claims_status_resuelto
    ClaimStatus.RECHAZADO -> R.string.feature_claims_status_rechazado
    ClaimStatus.REABIERTO -> R.string.feature_claims_status_reabierto
}

@StringRes
internal fun ClaimFormError.messageRes(): Int = when (this) {
    ClaimFormError.TYPE_REQUIRED -> R.string.feature_claims_error_type
    ClaimFormError.SEVERITY_REQUIRED -> R.string.feature_claims_error_severity
    ClaimFormError.SEVERITY_NOT_ALLOWED -> R.string.feature_claims_error_severity_not_allowed
    ClaimFormError.DESCRIPTION_LENGTH -> R.string.feature_claims_error_description
    ClaimFormError.PHOTO_REQUIRED -> R.string.feature_claims_error_photo
    ClaimFormError.TOO_MANY_PHOTOS -> R.string.feature_claims_error_too_many_photos
    ClaimFormError.LOCATION_REQUIRED -> R.string.feature_claims_error_location
    ClaimFormError.LOCATION_INACCURATE -> R.string.feature_claims_error_accuracy
    ClaimFormError.CONTACT_INVALID -> R.string.feature_claims_error_contact
    ClaimFormError.CONSENT_REQUIRED -> R.string.feature_claims_error_consent
}

@StringRes
internal fun SubmitRejection?.messageRes(): Int = when (this) {
    SubmitRejection.PHOTO_REQUIRED -> R.string.feature_claims_rejection_photo
    SubmitRejection.SEVERITY_NOT_ALLOWED -> R.string.feature_claims_rejection_severity
    SubmitRejection.DESCRIPTION_LENGTH -> R.string.feature_claims_rejection_description
    SubmitRejection.OUT_OF_AREA -> R.string.feature_claims_rejection_area
    SubmitRejection.DAILY_LIMIT -> R.string.feature_claims_rejection_daily
    SubmitRejection.UNKNOWN, null -> R.string.feature_claims_rejection_unknown
}

@StringRes
internal fun DeadlineLight.labelRes(): Int = when (this) {
    DeadlineLight.GREEN -> R.string.feature_claims_deadline_green
    DeadlineLight.YELLOW -> R.string.feature_claims_deadline_yellow
    DeadlineLight.RED -> R.string.feature_claims_deadline_red
}

private val DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
private val ZONE: ZoneId = ZoneId.of("America/Argentina/Cordoba")

/** Fecha y hora de Córdoba, sin importar la zona del teléfono. */
internal fun Instant.toLocalText(): String = DATE_TIME.format(atZone(ZONE))
