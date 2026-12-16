package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.CitizenClaimDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.ClaimPhotoDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.NearbyClaimDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.TimelineEventDto
import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimDraft
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimPhotos
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.NearbyClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ResolvedClaimRepository
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.database.dao.ClaimDao
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimPhotoEntity
import ar.gob.santacruzdellago.vscl.core.network.safeRequest
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Reclamos del vecino. La UI observa Room: los nuevos entran a la cola local y se envían en segundo
 * plano; [refresh] trae del servidor los propios y los seguidos con su historial.
 */
class OfflineFirstClaimsRepository(
    private val dao: ClaimDao,
    private val api: SupabaseApi,
    private val config: SupabaseConfig,
    private val scheduler: ClaimSyncScheduler,
    private val files: LocalFiles,
    private val clock: Clock,
) : ClaimsRepository,
    ResolvedClaimRepository {

    override fun observeClaims(): Flow<List<Claim>> = dao.observeClaims().map { list -> list.map { it.toDomain() } }

    override fun observeClaim(id: String): Flow<Claim?> =
        combine(dao.observeClaim(id), dao.observeEvents(id)) { claim, events -> claim?.toDomain(events) }

    override suspend fun refresh(): Result<Unit> {
        if (!config.isConfigured) return notConfigured()
        return safeRequest {
            // Sin sesión todavía no hay reclamos propios: no se crea un usuario solo por abrir la pestaña.
            if (api.hasSession()) download()
        }
    }

    private suspend fun download() {
        val claims = api.select(
            "citizen_claims",
            mapOf("select" to "*", "order" to "created_at.desc"),
            ListSerializer(CitizenClaimDto.serializer()),
        )
        val ids = claims.joinToString(",") { it.id }
        val events = if (claims.isEmpty()) {
            emptyList()
        } else {
            api.select(
                "claim_timeline",
                mapOf("claim_id" to "in.($ids)", "order" to "created_at.asc,id.asc"),
                ListSerializer(TimelineEventDto.serializer()),
            )
        }
        val previous = dao.sent().associateBy { it.id }
        dao.replaceSent(claims.map { it.toEntity(previous[it.id]) }, events.map { it.toEntity() })
    }

    override suspend fun enqueue(draft: ClaimDraft): String {
        val photos = draft.photos.mapIndexed { index, photo ->
            ClaimPhotoEntity(claimId = draft.localId, localPath = photo.path, remotePath = null, position = index)
        }
        dao.enqueue(draft.toPendingEntity(clock.instant()), photos)
        scheduler.schedule()
        return draft.localId
    }

    override suspend fun findNearby(typeId: Int, point: GeoPoint): Result<NearbyClaim?> {
        if (!config.isConfigured) return Result.success(null)
        return safeRequest {
            val body = buildJsonObject {
                put("p_type_id", typeId)
                put("p_latitude", point.latitude)
                put("p_longitude", point.longitude)
            }
            api.rpc(
                "find_nearby_open_claim",
                body,
                ListSerializer(NearbyClaimDto.serializer()),
            ).firstOrNull()?.toDomain()
        }
    }

    override suspend fun join(claimId: String, severity: ClaimSeverity?): Result<Unit> {
        if (!config.isConfigured) return notConfigured()
        return safeRequest {
            val body = buildJsonObject {
                put("p_claim_id", claimId)
                put("p_severity", severity?.name)
            }
            api.rpc("join_claim", body, Int.serializer())
        }.mapCatching { refresh().getOrThrow() }
    }

    override suspend fun rate(id: String, rating: Int, comment: String?): Result<Unit> {
        if (!config.isConfigured) return notConfigured()
        return safeRequest {
            val body = buildJsonObject {
                put("p_claim_id", id)
                put("p_rating", rating)
                put("p_comment", comment?.trim()?.takeIf { it.isNotEmpty() })
            }
            api.rpcUnit("rate_claim", body)
        }.mapCatching { refresh().getOrThrow() }
    }

    override suspend fun reopen(id: String, reason: String?): Result<Unit> {
        if (!config.isConfigured) return notConfigured()
        return safeRequest {
            val body = buildJsonObject {
                put("p_claim_id", id)
                put("p_to", ClaimStatus.REABIERTO.name)
                put("p_public_note", reason?.trim()?.takeIf { it.isNotEmpty() })
            }
            api.rpc("change_claim_status", body, JsonElement.serializer())
        }.mapCatching { refresh().getOrThrow() }
    }

    override suspend fun photos(id: String): Result<ClaimPhotos> {
        if (!config.isConfigured) return Result.success(ClaimPhotos(emptyList(), emptyList()))
        return safeRequest {
            val rows = api.select(
                "claim_photos",
                mapOf("select" to "path,kind", "claim_id" to "eq.$id", "order" to "id.asc"),
                ListSerializer(ClaimPhotoDto.serializer()),
            )
            val urls = api.signedUrls(PHOTO_BUCKET, rows.map { it.path }, SIGNED_URL_SECONDS)
            fun of(kind: String) = rows.filter { it.kind == kind }.mapNotNull { urls[it.path] }
            ClaimPhotos(before = of("VECINO"), after = of("CIERRE"))
        }
    }

    override suspend fun retry(id: String) {
        dao.markPending(id)
        scheduler.schedule()
    }

    override suspend fun discard(id: String) {
        dao.photos(id).forEach { files.delete(it.localPath) }
        dao.delete(id)
    }
}

internal fun notConfigured(): Result<Nothing> =
    Result.failure(AppError.Unknown(IllegalStateException("Supabase sin configurar")))

private const val PHOTO_BUCKET = "claim-photos"

/** Las URLs firmadas duran lo justo para ver la pantalla; al volver se piden de nuevo. */
private const val SIGNED_URL_SECONDS = 600
