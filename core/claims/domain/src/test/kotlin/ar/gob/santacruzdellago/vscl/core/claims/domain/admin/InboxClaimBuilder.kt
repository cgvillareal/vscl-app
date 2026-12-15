package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import java.time.Instant

val NOW: Instant = Instant.parse("2026-12-16T15:00:00Z")

fun inboxClaim(
    id: String = "c1",
    status: ClaimStatus = ClaimStatus.ASIGNADO,
    severity: ClaimSeverity = ClaimSeverity.MEDIA,
    confirmed: Boolean = true,
    dueAt: Instant? = NOW.plusSeconds(86_400),
    followers: Int = 0,
    followersMax: ClaimSeverity? = null,
    assignee: String? = null,
    mitigationDueAt: Instant? = null,
    mitigatedAt: Instant? = null,
    typeId: Int = 2,
    createdAt: Instant = NOW.minusSeconds(86_400),
) = InboxClaim(
    id = id, code = "R-2026-$id", typeId = typeId, typeName = "Bache", areaId = 3, areaName = "Obras Públicas",
    status = status, severity = severity, reportedSeverity = severity, severityConfirmed = confirmed,
    description = "Pozo grande", address = null, reference = null, contact = null,
    location = GeoPoint(-31.37, -64.52), assigneeId = assignee, assigneeName = null, createdAt = createdAt,
    firstResponseDueAt = null, firstResponseAt = null, dueAt = dueAt, mitigationDueAt = mitigationDueAt,
    mitigatedAt = mitigatedAt, resolvedAt = null, followers = followers, followersMaxSeverity = followersMax,
)
