package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Perfil tal como lo devuelve `my_staff_profile()`; también es lo que se guarda en DataStore. */
@Serializable
data class StaffProfileDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val role: String,
    @SerialName("area_id") val areaId: Int? = null,
    @SerialName("area_name") val areaName: String? = null,
)

@Serializable
internal data class StaffClaimDto(
    val id: String,
    val code: String,
    @SerialName("type_id") val typeId: Int,
    @SerialName("type_name") val typeName: String,
    @SerialName("area_id") val areaId: Int? = null,
    @SerialName("area_name") val areaName: String? = null,
    val status: String,
    val severity: String,
    @SerialName("reported_severity") val reportedSeverity: String,
    @SerialName("severity_confirmed") val severityConfirmed: Boolean,
    val description: String,
    val address: String? = null,
    val reference: String? = null,
    val contact: String? = null,
    val latitude: Double,
    val longitude: Double,
    @SerialName("assignee_id") val assigneeId: String? = null,
    @SerialName("assignee_name") val assigneeName: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("first_response_due_at") val firstResponseDueAt: String? = null,
    @SerialName("first_response_at") val firstResponseAt: String? = null,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("mitigation_due_at") val mitigationDueAt: String? = null,
    @SerialName("mitigated_at") val mitigatedAt: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    val followers: Int = 0,
    @SerialName("followers_max_severity") val followersMaxSeverity: String? = null,
    val rating: Int? = null,
    @SerialName("rating_comment") val ratingComment: String? = null,
)

@Serializable
internal data class StaffEventDto(
    val id: Long,
    val kind: String,
    @SerialName("to_status") val toStatus: String? = null,
    @SerialName("from_severity") val fromSeverity: String? = null,
    @SerialName("to_severity") val toSeverity: String? = null,
    @SerialName("area_name") val areaName: String? = null,
    @SerialName("actor_name") val actorName: String? = null,
    @SerialName("public_note") val publicNote: String? = null,
    @SerialName("internal_note") val internalNote: String? = null,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
internal data class PhotoDto(val path: String, val kind: String)

@Serializable
internal data class StaffMemberDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val role: String,
)

@Serializable
internal data class AreaDto(val id: Int, val name: String)

@Serializable
internal data class AreaPerformanceDto(
    @SerialName("area_id") val areaId: Int,
    @SerialName("area_name") val areaName: String,
    @SerialName("open_count") val open: Int,
    @SerialName("overdue_count") val overdue: Int,
    @SerialName("high_open_count") val highOpen: Int,
    @SerialName("created_count") val created: Int,
    @SerialName("resolved_count") val resolved: Int,
    @SerialName("avg_first_response_hours") val avgFirstResponseHours: Double? = null,
    @SerialName("avg_resolution_days") val avgResolutionDays: Double? = null,
    @SerialName("within_deadline_pct") val withinDeadlinePct: Double? = null,
    @SerialName("mitigated_on_time_pct") val mitigatedOnTimePct: Double? = null,
    @SerialName("high_reclassified_pct") val highReclassifiedPct: Double? = null,
    @SerialName("avg_rating") val avgRating: Double? = null,
)
