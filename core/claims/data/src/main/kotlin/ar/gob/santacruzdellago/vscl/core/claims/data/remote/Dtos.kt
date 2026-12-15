package ar.gob.santacruzdellago.vscl.core.claims.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClaimTypeDto(
    val id: Int,
    val code: String,
    val name: String,
    val icon: String? = null,
    @SerialName("photo_required") val photoRequired: Boolean = false,
    @SerialName("allowed_severities") val allowedSeverities: List<String>,
    @SerialName("severity_help") val severityHelp: Map<String, String> = emptyMap(),
    @SerialName("description_hint") val descriptionHint: String? = null,
    @SerialName("urgent_action") val urgentAction: String? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

/** Fila de la vista `citizen_claims`. */
@Serializable
data class CitizenClaimDto(
    val id: String,
    val code: String,
    @SerialName("type_id") val typeId: Int,
    @SerialName("type_name") val typeName: String,
    @SerialName("area_name") val areaName: String? = null,
    val status: String,
    val severity: String,
    @SerialName("reported_severity") val reportedSeverity: String,
    val description: String,
    val address: String? = null,
    val reference: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("is_mine") val isMine: Boolean,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    val rating: Int? = null,
    @SerialName("rating_comment") val ratingComment: String? = null,
)

/** Fila de `claim_photos` visible para el vecino. */
@Serializable
data class ClaimPhotoDto(val path: String, val kind: String)

/** Fila de la vista `claim_timeline` (sin notas internas). */
@Serializable
data class TimelineEventDto(
    val id: Long,
    @SerialName("claim_id") val claimId: String,
    val kind: String,
    @SerialName("to_status") val toStatus: String? = null,
    @SerialName("from_severity") val fromSeverity: String? = null,
    @SerialName("to_severity") val toSeverity: String? = null,
    @SerialName("area_name") val areaName: String? = null,
    @SerialName("public_note") val publicNote: String? = null,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class SubmitResultDto(
    val id: String,
    val code: String,
    val status: String,
    @SerialName("area_name") val areaName: String? = null,
    @SerialName("due_at") val dueAt: String? = null,
)

@Serializable
data class NearbyClaimDto(
    val id: String,
    val code: String,
    val status: String,
    val severity: String,
    val followers: Int,
    @SerialName("distance_m") val distanceMeters: Double,
    @SerialName("is_mine") val isMine: Boolean,
    @SerialName("is_following") val isFollowing: Boolean,
)
