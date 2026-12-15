package ar.gob.santacruzdellago.vscl.core.claims.domain

import java.time.Duration
import java.time.Instant

/** Reclamo abierto cercano del mismo tipo: se ofrece sumarse en lugar de duplicarlo. */
data class NearbyClaim(
    val id: String,
    val code: String,
    val status: ClaimStatus,
    val severity: ClaimSeverity,
    val followers: Int,
    val distanceMeters: Double,
    val isMine: Boolean,
    val isFollowing: Boolean,
)

/** Estado del reclamo en el teléfono antes de que el servidor lo confirme. */
enum class SyncState { PENDING, SENT, FAILED }

/** Motivos por los que el servidor rechaza un alta: el vecino ve un texto para cada uno. */
enum class SubmitRejection {
    PHOTO_REQUIRED,
    SEVERITY_NOT_ALLOWED,
    DESCRIPTION_LENGTH,
    OUT_OF_AREA,
    DAILY_LIMIT,
    UNKNOWN,
}

data class ClaimEvent(
    val kind: Kind,
    val toStatus: ClaimStatus? = null,
    val fromSeverity: ClaimSeverity? = null,
    val toSeverity: ClaimSeverity? = null,
    val areaName: String? = null,
    val publicNote: String? = null,
    val createdAt: Instant,
) {
    enum class Kind { STATUS, SEVERITY, MITIGATED, NOTE }
}

/**
 * Reclamo del vecino (propio o seguido). Mientras está en la cola local no tiene código ni plazos:
 * [syncState] dice si falta enviarlo o si el servidor lo rechazó ([rejection]).
 */
data class Claim(
    val id: String,
    val code: String?,
    val typeName: String,
    val status: ClaimStatus,
    val severity: ClaimSeverity,
    val reportedSeverity: ClaimSeverity,
    val description: String,
    val address: String? = null,
    val areaName: String? = null,
    val createdAt: Instant,
    val dueAt: Instant? = null,
    val isMine: Boolean = true,
    val syncState: SyncState = SyncState.SENT,
    val rejection: SubmitRejection? = null,
    val timeline: List<ClaimEvent> = emptyList(),
)

/** Semáforo de un reclamo abierto con plazo; null si está cerrado, en la cola o sin plazo (“Otros” sin asignar). */
fun Claim.deadlineLight(now: Instant): DeadlineLight? {
    val due = dueAt ?: return null
    return if (status.isOpen && syncState == SyncState.SENT) DeadlineLight.of(createdAt, due, now) else null
}

/** El área cambió la severidad que eligió el vecino: el seguimiento lo explica con el motivo. */
val Claim.severityAdjusted: Boolean get() = severity != reportedSeverity

/** Último motivo visible de un ajuste de severidad, si hubo. */
fun Claim.severityReason(): String? =
    timeline.lastOrNull { it.kind == ClaimEvent.Kind.SEVERITY && it.toSeverity == severity }?.publicNote

/** Semáforo del plazo: verde con más del 50 % disponible, amarillo por debajo, rojo vencido. */
enum class DeadlineLight {
    GREEN,
    YELLOW,
    RED,
    ;

    companion object {
        private const val HALF = 0.5

        fun of(start: Instant, due: Instant, now: Instant): DeadlineLight {
            val total = Duration.between(start, due).toMillis()
            val left = Duration.between(now, due).toMillis()
            return when {
                left <= 0 -> RED
                total > 0 && left.toDouble() / total > HALF -> GREEN
                else -> YELLOW
            }
        }
    }
}
