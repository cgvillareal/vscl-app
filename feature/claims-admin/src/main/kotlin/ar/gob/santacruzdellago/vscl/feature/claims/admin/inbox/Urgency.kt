package ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox

import androidx.annotation.StringRes
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import java.time.Duration
import java.time.Instant

/** Un lapso en la unidad más grande que no da cero: “45 min”, “5 h”, “3 d”. */
data class Span(@param:StringRes val unit: Int, val amount: Int) {
    companion object {
        fun of(duration: Duration): Span {
            val minutes = duration.toMinutes().coerceAtLeast(1)
            return when {
                minutes < MINUTES_PER_HOUR -> Span(R.string.feature_claims_admin_minutes, minutes.toInt())

                minutes < MINUTES_PER_DAY ->
                    Span(R.string.feature_claims_admin_hours, (minutes / MINUTES_PER_HOUR).toInt())

                else -> Span(R.string.feature_claims_admin_days, (minutes / MINUTES_PER_DAY).toInt())
            }
        }

        private const val MINUTES_PER_HOUR = 60L
        private const val MINUTES_PER_DAY = 1_440L
    }
}

/**
 * Lo más urgente de un reclamo, en el orden del plan: primero la medida inmediata de los altos, después
 * la primera respuesta, después el vencimiento. [isLate] lo marca en rojo, además de decirlo con texto.
 */
data class Urgency(@param:StringRes val text: Int, val span: Span? = null, val isLate: Boolean = false)

internal fun InboxClaim.urgency(now: Instant): Urgency {
    val mitigation = mitigationDueAt?.takeIf { mitigationPending }
    val response = firstResponseDueAt?.takeIf { isOpen && firstResponseAt == null }
    return when {
        !isOpen -> Urgency(status.labelForClosed())

        mitigation != null && mitigation <= now ->
            Urgency(R.string.feature_claims_admin_urgency_mitigate_overdue, isLate = true)

        mitigation != null -> Urgency(R.string.feature_claims_admin_urgency_mitigate, between(now, mitigation))

        response != null && response <= now ->
            Urgency(R.string.feature_claims_admin_urgency_respond_overdue, between(response, now), isLate = true)

        response != null -> Urgency(R.string.feature_claims_admin_urgency_respond, between(now, response))

        else -> deadline(now)
    }
}

private fun InboxClaim.deadline(now: Instant): Urgency {
    val due = dueAt
    return when {
        status == ClaimStatus.EN_ESPERA -> Urgency(R.string.feature_claims_admin_urgency_paused)
        due == null -> Urgency(R.string.feature_claims_admin_urgency_none)
        due <= now -> Urgency(R.string.feature_claims_admin_urgency_overdue, between(due, now), isLate = true)
        else -> Urgency(R.string.feature_claims_admin_urgency_due, between(now, due))
    }
}

private fun ClaimStatus.labelForClosed(): Int = if (this ==
    ClaimStatus.RECHAZADO
) {
    R.string.feature_claims_admin_status_rechazado
} else {
    R.string.feature_claims_admin_status_resuelto
}

private fun between(from: Instant, to: Instant) = Span.of(Duration.between(from, to))
