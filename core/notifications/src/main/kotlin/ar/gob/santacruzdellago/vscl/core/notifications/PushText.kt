package ar.gob.santacruzdellago.vscl.core.notifications

import androidx.annotation.StringRes

/** Texto de la notificación como recursos; los argumentos [ResArg] también se traducen. */
data class PushText(
    @param:StringRes val title: Int,
    val titleArgs: List<Any>,
    @param:StringRes val body: Int,
    val bodyArgs: List<Any>,
)

/** Argumento que es a su vez un recurso de texto (por ejemplo, el nombre de la severidad). */
data class ResArg(@param:StringRes val id: Int)

/** La severidad nunca va solo con color: siempre con su nombre. */
@StringRes
internal fun severityLabel(severity: String?): Int = when (severity) {
    "BAJA" -> R.string.push_severity_low
    "MEDIA" -> R.string.push_severity_medium
    "ALTA" -> R.string.push_severity_high
    else -> R.string.push_severity_unknown
}

fun PushMessage.text(app: PushApp): PushText = when (this) {
    is PushMessage.StaffAlert -> PushText(
        title = when (kind) {
            "OVERDUE" -> R.string.push_alert_overdue_title
            "ESCALATED" -> R.string.push_alert_escalated_title
            else -> R.string.push_alert_high_unanswered_title
        },
        titleArgs = listOf(code),
        body = when (kind) {
            "OVERDUE" -> R.string.push_alert_overdue_body
            "ESCALATED" -> R.string.push_alert_escalated_body
            else -> R.string.push_alert_high_unanswered_body
        },
        bodyArgs = listOf(typeName),
    )

    is PushMessage.ClaimEvent -> if (app == PushApp.GESTION) {
        // Gestión solo recibe eventos por reclamos nuevos.
        PushText(
            R.string.push_new_claim_title,
            listOf(code),
            R.string.push_new_claim_body,
            listOf(typeName, ResArg(severityLabel(severity))),
        )
    } else {
        PushText(R.string.push_claim_title, listOf(typeName, code), citizenBody(), emptyList())
    }
}

@StringRes
private fun PushMessage.ClaimEvent.citizenBody(): Int = when (kind) {
    "SEVERITY" -> when (severity) {
        "ALTA" -> R.string.push_severity_changed_high
        "MEDIA" -> R.string.push_severity_changed_medium
        else -> R.string.push_severity_changed_low
    }

    "MITIGATED" -> R.string.push_mitigated

    "NOTE" -> R.string.push_note

    else -> statusBody(status)
}

@StringRes
private fun statusBody(status: String?): Int = when (status) {
    "ASIGNADO" -> R.string.push_status_assigned
    "EN_CURSO" -> R.string.push_status_in_progress
    "EN_ESPERA" -> R.string.push_status_on_hold
    "DERIVADO" -> R.string.push_status_forwarded
    "RESUELTO" -> R.string.push_status_resolved
    "RECHAZADO" -> R.string.push_status_rejected
    "REABIERTO" -> R.string.push_status_reopened
    else -> R.string.push_status_updated
}
