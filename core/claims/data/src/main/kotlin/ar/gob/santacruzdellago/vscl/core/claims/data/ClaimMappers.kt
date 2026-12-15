package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.CitizenClaimDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.ClaimTypeDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.NearbyClaimDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.TimelineEventDto
import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimDraft
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimType
import ar.gob.santacruzdellago.vscl.core.claims.domain.NearbyClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.SubmitRejection
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEventEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimTypeEntity
import java.time.Instant
import java.time.OffsetDateTime

internal fun parseTimestamp(value: String): Instant = OffsetDateTime.parse(value).toInstant()

private inline fun <reified E : Enum<E>> enumOrNull(value: String?): E? = enumValues<E>().find { it.name == value }

private fun severityOf(value: String?) = enumOrNull<ClaimSeverity>(value) ?: ClaimSeverity.MEDIA

internal fun ClaimTypeDto.toEntity() = ClaimTypeEntity(
    id = id,
    code = code,
    name = name,
    icon = icon,
    photoRequired = photoRequired,
    allowedSeverities = allowedSeverities.joinToString(","),
    helpBaja = severityHelp["BAJA"],
    helpMedia = severityHelp["MEDIA"],
    helpAlta = severityHelp["ALTA"],
    descriptionHint = descriptionHint,
    urgentAction = urgentAction,
    sortOrder = sortOrder,
)

internal fun ClaimTypeEntity.toDomain() = ClaimType(
    id = id,
    code = code,
    name = name,
    icon = icon,
    photoRequired = photoRequired,
    allowedSeverities = allowedSeverities.split(",").mapNotNull { enumOrNull<ClaimSeverity>(it) }.toSet(),
    severityHelp = listOfNotNull(
        helpBaja?.let { ClaimSeverity.BAJA to it },
        helpMedia?.let { ClaimSeverity.MEDIA to it },
        helpAlta?.let { ClaimSeverity.ALTA to it },
    ).toMap(),
    descriptionHint = descriptionHint,
    urgentAction = urgentAction,
)

/** Lo que solo sabe el teléfono (ubicación exacta, contacto) se conserva de la fila anterior. */
internal fun CitizenClaimDto.toEntity(previous: ClaimEntity?) = ClaimEntity(
    id = id,
    code = code,
    typeId = typeId,
    typeName = typeName,
    status = status,
    severity = severity,
    reportedSeverity = reportedSeverity,
    description = description,
    lat = previous?.lat,
    lng = previous?.lng,
    address = address,
    reference = reference,
    contact = previous?.contact,
    areaName = areaName,
    createdAt = parseTimestamp(createdAt).toEpochMilli(),
    dueAt = dueAt?.let { parseTimestamp(it).toEpochMilli() },
    isMine = isMine,
    syncState = SyncState.SENT.name,
    rejection = null,
    resolvedAt = resolvedAt?.let { parseTimestamp(it).toEpochMilli() },
    rating = rating,
    ratingComment = ratingComment,
)

internal fun TimelineEventDto.toEntity() = ClaimEventEntity(
    id = id,
    claimId = claimId,
    kind = kind,
    toStatus = toStatus,
    fromSeverity = fromSeverity,
    toSeverity = toSeverity,
    areaName = areaName,
    publicNote = publicNote,
    createdAt = parseTimestamp(createdAt).toEpochMilli(),
)

internal fun ClaimEventEntity.toDomain() = ClaimEvent(
    kind = enumOrNull<ClaimEvent.Kind>(kind) ?: ClaimEvent.Kind.NOTE,
    toStatus = enumOrNull<ClaimStatus>(toStatus),
    fromSeverity = enumOrNull<ClaimSeverity>(fromSeverity),
    toSeverity = enumOrNull<ClaimSeverity>(toSeverity),
    areaName = areaName,
    publicNote = publicNote,
    createdAt = Instant.ofEpochMilli(createdAt),
)

internal fun ClaimEntity.toDomain(events: List<ClaimEventEntity> = emptyList()) = Claim(
    id = id,
    code = code,
    typeName = typeName,
    status = enumOrNull<ClaimStatus>(status) ?: ClaimStatus.RECIBIDO,
    severity = severityOf(severity),
    reportedSeverity = severityOf(reportedSeverity),
    description = description,
    address = address,
    areaName = areaName,
    createdAt = Instant.ofEpochMilli(createdAt),
    dueAt = dueAt?.let(Instant::ofEpochMilli),
    resolvedAt = resolvedAt?.let(Instant::ofEpochMilli),
    rating = rating,
    ratingComment = ratingComment,
    isMine = isMine,
    syncState = enumOrNull<SyncState>(syncState) ?: SyncState.PENDING,
    rejection = enumOrNull<SubmitRejection>(rejection),
    timeline = events.map { it.toDomain() },
)

/** Reclamo nuevo en la cola: sin código ni plazos hasta que lo confirme el servidor. */
internal fun ClaimDraft.toPendingEntity(now: Instant): ClaimEntity {
    val type = requireNotNull(type) { "falta el tipo" }
    val severity = requireNotNull(severity) { "falta la severidad" }
    val location = requireNotNull(location) { "falta la ubicación" }
    return ClaimEntity(
        id = localId,
        code = null,
        typeId = type.id,
        typeName = type.name,
        status = ClaimStatus.RECIBIDO.name,
        severity = severity.name,
        reportedSeverity = severity.name,
        description = description.trim(),
        lat = location.point.latitude,
        lng = location.point.longitude,
        address = location.address,
        reference = reference.trim().ifEmpty { null },
        contact = contact.trim().ifEmpty { null },
        areaName = null,
        createdAt = now.toEpochMilli(),
        dueAt = null,
        isMine = true,
        syncState = SyncState.PENDING.name,
        rejection = null,
    )
}

internal fun NearbyClaimDto.toDomain() = NearbyClaim(
    id = id,
    code = code,
    status = enumOrNull<ClaimStatus>(status) ?: ClaimStatus.RECIBIDO,
    severity = severityOf(severity),
    followers = followers,
    distanceMeters = distanceMeters,
    isMine = isMine,
    isFollowing = isFollowing,
)

internal fun rejectionOf(message: String): SubmitRejection =
    enumOrNull<SubmitRejection>(message) ?: SubmitRejection.UNKNOWN
