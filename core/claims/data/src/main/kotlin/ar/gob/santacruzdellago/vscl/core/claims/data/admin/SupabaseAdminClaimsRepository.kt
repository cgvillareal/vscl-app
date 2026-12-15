package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AdminClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.PhotoKind
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffEvent
import java.time.Clock
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer

/**
 * Bandeja del personal, en memoria. A diferencia de la app del vecino no se guarda en Room: tiene datos
 * de contacto de los vecinos y no deben quedar en el teléfono del agente.
 */
class SupabaseAdminClaimsRepository(private val api: SupabaseApi, private val clock: Clock) : AdminClaimsRepository {
    private val inbox = MutableStateFlow<List<InboxClaim>>(emptyList())

    override fun observeInbox(): Flow<List<InboxClaim>> = inbox

    override suspend fun refreshInbox(): Result<Unit> = runCatchingSupabase {
        // Abiertos, y los cerrados del último mes para poder revisarlos con el filtro “Ver cerrados”.
        val since = clock.instant().minus(CLOSED_DAYS, ChronoUnit.DAYS)
        val query = mapOf(
            "or" to "(status.not.in.(RESUELTO,RECHAZADO),created_at.gte.$since)",
            "limit" to INBOX_LIMIT.toString(),
        )
        inbox.value = api.select("staff_claims", query, ListSerializer(StaffClaimDto.serializer()))
            .map { it.toDomain() }
    }

    /** Vuelve a leer un reclamo después de una acción, sin traer toda la bandeja. */
    suspend fun refreshClaim(id: String): Result<Unit> = runCatchingSupabase {
        val fresh = api.select("staff_claims", mapOf("id" to "eq.$id"), ListSerializer(StaffClaimDto.serializer()))
            .firstOrNull()?.toDomain()
        inbox.value = inbox.value.filterNot { it.id == id } + listOfNotNull(fresh)
    }

    override fun observeClaim(id: String): Flow<InboxClaim?> =
        inbox.map { claims -> claims.find { it.id == id } }.distinctUntilChanged()

    override suspend fun history(id: String): Result<List<StaffEvent>> = runCatchingSupabase {
        api.select(
            "staff_claim_events",
            mapOf("claim_id" to "eq.$id", "order" to "created_at.asc,id.asc"),
            ListSerializer(StaffEventDto.serializer()),
        ).map { it.toDomain() }
    }

    override suspend fun photos(id: String): Result<List<ClaimPhoto>> = runCatchingSupabase {
        val photos = api.select(
            "claim_photos",
            mapOf("claim_id" to "eq.$id", "select" to "path,kind", "order" to "id.asc"),
            ListSerializer(PhotoDto.serializer()),
        )
        val urls = api.signedUrls(BUCKET, photos.map { it.path }, SIGNED_URL_SECONDS)
        photos.mapNotNull { photo -> urls[photo.path]?.let { ClaimPhoto(it, PhotoKind.valueOf(photo.kind)) } }
    }

    private companion object {
        const val BUCKET = "claim-photos"
        const val SIGNED_URL_SECONDS = 600
        const val CLOSED_DAYS = 30L
        const val INBOX_LIMIT = 500
    }
}
