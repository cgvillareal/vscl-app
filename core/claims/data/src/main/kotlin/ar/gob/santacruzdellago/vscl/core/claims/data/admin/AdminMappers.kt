package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import ar.gob.santacruzdellago.vscl.core.claims.data.parseTimestamp
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.Area
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AreaPerformance
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffMember
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffProfile
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffRole
import java.time.Instant

private fun timestamp(text: String): Instant = parseTimestamp(text)

private fun String?.toInstantOrNull(): Instant? = this?.let(::parseTimestamp)

internal fun StaffProfileDto.toDomain() = StaffProfile(userId, displayName, StaffRole.valueOf(role), areaId, areaName)

internal fun StaffClaimDto.toDomain() = InboxClaim(
    id = id,
    code = code,
    typeId = typeId,
    typeName = typeName,
    areaId = areaId,
    areaName = areaName,
    status = ClaimStatus.valueOf(status),
    severity = ClaimSeverity.valueOf(severity),
    reportedSeverity = ClaimSeverity.valueOf(reportedSeverity),
    severityConfirmed = severityConfirmed,
    description = description,
    address = address,
    reference = reference,
    contact = contact,
    location = GeoPoint(latitude, longitude),
    assigneeId = assigneeId,
    assigneeName = assigneeName,
    createdAt = timestamp(createdAt),
    firstResponseDueAt = firstResponseDueAt.toInstantOrNull(),
    firstResponseAt = firstResponseAt.toInstantOrNull(),
    dueAt = dueAt.toInstantOrNull(),
    mitigationDueAt = mitigationDueAt.toInstantOrNull(),
    mitigatedAt = mitigatedAt.toInstantOrNull(),
    resolvedAt = resolvedAt.toInstantOrNull(),
    followers = followers,
    followersMaxSeverity = followersMaxSeverity?.let(ClaimSeverity::valueOf),
    rating = rating,
    ratingComment = ratingComment?.takeIf { it.isNotBlank() },
)

internal fun StaffEventDto.toDomain() = StaffEvent(
    event = ClaimEvent(
        kind = ClaimEvent.Kind.valueOf(kind),
        toStatus = toStatus?.let(ClaimStatus::valueOf),
        fromSeverity = fromSeverity?.let(ClaimSeverity::valueOf),
        toSeverity = toSeverity?.let(ClaimSeverity::valueOf),
        areaName = areaName,
        publicNote = publicNote,
        createdAt = timestamp(createdAt),
    ),
    actorName = actorName,
    internalNote = internalNote,
)

internal fun StaffMemberDto.toDomain() = StaffMember(userId, displayName, StaffRole.valueOf(role))

internal fun AreaDto.toDomain() = Area(id, name)

internal fun AreaPerformanceDto.toDomain() = AreaPerformance(
    areaId = areaId,
    areaName = areaName,
    open = open,
    overdue = overdue,
    highOpen = highOpen,
    created = created,
    resolved = resolved,
    avgFirstResponseHours = avgFirstResponseHours,
    avgResolutionDays = avgResolutionDays,
    withinDeadlinePct = withinDeadlinePct,
    mitigatedOnTimePct = mitigatedOnTimePct,
    highReclassifiedPct = highReclassifiedPct,
    avgRating = avgRating,
)
