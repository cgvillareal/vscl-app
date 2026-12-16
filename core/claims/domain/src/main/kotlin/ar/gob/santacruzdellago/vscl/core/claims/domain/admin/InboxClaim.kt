package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import java.time.Instant

/** Reclamo tal como lo ve el personal (vista `staff_claims`): con contacto, ubicación y vecinos sumados. */
data class InboxClaim(
    val id: String,
    val code: String,
    val typeId: Int,
    val typeName: String,
    val areaId: Int?,
    val areaName: String?,
    val status: ClaimStatus,
    val severity: ClaimSeverity,
    val reportedSeverity: ClaimSeverity,
    val severityConfirmed: Boolean,
    val description: String,
    val address: String?,
    val reference: String?,
    val contact: String?,
    val location: GeoPoint,
    val assigneeId: String?,
    val assigneeName: String?,
    val createdAt: Instant,
    val firstResponseDueAt: Instant?,
    val firstResponseAt: Instant?,
    val dueAt: Instant?,
    val mitigationDueAt: Instant?,
    val mitigatedAt: Instant?,
    val resolvedAt: Instant?,
    val followers: Int,
    val followersMaxSeverity: ClaimSeverity?,
    /** Calificación de quien hizo el reclamo (1 a 5) y su comentario, una vez resuelto. */
    val rating: Int? = null,
    val ratingComment: String? = null,
) {
    val isOpen: Boolean get() = status.isOpen

    /** Sin confirmar por el área, o un vecino que se sumó marcó una severidad mayor. */
    val needsSeverityReview: Boolean
        get() = isOpen && (!severityConfirmed || (followersMaxSeverity != null && followersMaxSeverity > severity))

    /** Alta sin “Zona asegurada” todavía. */
    val mitigationPending: Boolean get() = isOpen && mitigationDueAt != null && mitigatedAt == null

    val isUnassigned: Boolean get() = isOpen && assigneeId == null

    /** En espera el reloj está detenido: no vence. */
    fun isOverdue(now: Instant): Boolean = isOpen && status != ClaimStatus.EN_ESPERA && dueAt?.isBefore(now) == true

    fun deadlineLight(now: Instant): DeadlineLight? =
        dueAt?.takeIf { isOpen }?.let { DeadlineLight.of(createdAt, it, now) }
}

/** Orden de la bandeja del plan: severidad, después vencimiento, después vecinos sumados. */
object InboxOrder : Comparator<InboxClaim> {
    private val comparator = compareByDescending<InboxClaim> { it.severity }
        .thenBy(nullsLast()) { it.dueAt }
        .thenByDescending { it.followers }
        .thenBy { it.createdAt }

    override fun compare(a: InboxClaim, b: InboxClaim): Int = comparator.compare(a, b)
}

/** Filtros de la bandeja. Vacío = sin filtrar por ese criterio. */
data class InboxFilter(
    val severities: Set<ClaimSeverity> = emptySet(),
    val statuses: Set<ClaimStatus> = emptySet(),
    val typeIds: Set<Int> = emptySet(),
    val onlyOverdue: Boolean = false,
    val onlyUnassigned: Boolean = false,
    val onlyUnconfirmed: Boolean = false,
    val includeClosed: Boolean = false,
) {
    val isActive: Boolean get() = this != InboxFilter()

    fun apply(claims: List<InboxClaim>, now: Instant): List<InboxClaim> = claims.filter { claim ->
        (includeClosed || claim.isOpen) &&
            (severities.isEmpty() || claim.severity in severities) &&
            (statuses.isEmpty() || claim.status in statuses) &&
            (typeIds.isEmpty() || claim.typeId in typeIds) &&
            (!onlyOverdue || claim.isOverdue(now)) &&
            (!onlyUnassigned || claim.isUnassigned) &&
            (!onlyUnconfirmed || claim.needsSeverityReview)
    }.sortedWith(InboxOrder)
}

/** Resumen del encabezado de la bandeja (boceto 11): “24 abiertos · Alta 2 · Vencidos 1”. */
data class InboxSummary(val open: Int, val high: Int, val overdue: Int) {
    companion object {
        fun of(claims: List<InboxClaim>, now: Instant): InboxSummary {
            val open = claims.filter { it.isOpen }
            return InboxSummary(
                open.size,
                open.count {
                    it.severity == ClaimSeverity.ALTA
                },
                open.count { it.isOverdue(now) },
            )
        }
    }
}
