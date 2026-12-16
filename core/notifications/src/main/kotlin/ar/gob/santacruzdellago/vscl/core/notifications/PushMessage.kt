package ar.gob.santacruzdellago.vscl.core.notifications

/** Qué app recibe el aviso: define los canales y el esquema del deep link. */
enum class PushApp(val deepLinkScheme: String, val defaultChannel: PushChannel) {
    VECINO("vscl", PushChannel.MIS_RECLAMOS),
    GESTION("vscl-gestion", PushChannel.GESTION),
    ;

    val channels: List<PushChannel>
        get() = listOf(defaultChannel, PushChannel.URGENTES)

    /** Base del deep link al detalle de un reclamo; la navegación le agrega `/{id}`. */
    val claimDeepLinkBase: String
        get() = "$deepLinkScheme://reclamos"

    fun claimDeepLink(claimId: String): String = "$claimDeepLinkBase/$claimId"
}

enum class PushChannel(val id: String) {
    MIS_RECLAMOS("mis_reclamos"),
    GESTION("gestion"),
    URGENTES("urgentes"),
}

/**
 * Mensaje de datos que manda la Edge Function `notify-claim`. Trae datos, no texto: la app lo arma
 * con sus recursos (y así se puede traducir y probar).
 */
sealed interface PushMessage {
    val claimId: String
    val code: String
    val typeName: String
    val channel: PushChannel
    val severity: String?

    /** Fila de `claim_events`: STATUS, SEVERITY, MITIGATED o NOTE. */
    data class ClaimEvent(
        override val claimId: String,
        override val code: String,
        override val typeName: String,
        override val channel: PushChannel,
        override val severity: String?,
        val kind: String,
        val status: String?,
    ) : PushMessage

    /** Fila de `staff_alerts`: OVERDUE, ESCALATED o HIGH_UNANSWERED. */
    data class StaffAlert(
        override val claimId: String,
        override val code: String,
        override val typeName: String,
        override val channel: PushChannel,
        override val severity: String?,
        val kind: String,
    ) : PushMessage

    companion object {
        /** Devuelve null si el mensaje no es de reclamos o le faltan datos. */
        fun parse(data: Map<String, String>, app: PushApp): PushMessage? {
            val claimId = data["claim_id"]?.takeIf { it.isNotBlank() } ?: return null
            val code = data["code"].orEmpty()
            val typeName = data["type_name"].orEmpty()
            val channel = PushChannel.entries.firstOrNull { it.name == data["channel"] }
                ?.takeIf { it in app.channels }
                ?: app.defaultChannel
            val severity = data["severity"]
            return when (data["source"]) {
                "claim_events" -> data["event_kind"]?.let {
                    ClaimEvent(claimId, code, typeName, channel, severity, kind = it, status = data["status"])
                }

                "staff_alerts" -> data["alert_kind"]?.let {
                    StaffAlert(claimId, code, typeName, channel, severity, kind = it)
                }

                else -> null
            }
        }
    }
}
