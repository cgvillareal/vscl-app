package ar.gob.santacruzdellago.vscl.feature.claims

import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimDraft
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimPhotos
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimType
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimTypesRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ConsentStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.NearbyClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.PhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.ResolvedClaimRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.location.DeviceLocation
import ar.gob.santacruzdellago.vscl.core.location.LocationProvider
import ar.gob.santacruzdellago.vscl.core.location.ReverseGeocoder
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

val LUMINARIA = ClaimType(
    id = 1,
    code = "LUMINARIA",
    name = "Luminaria",
    photoRequired = true,
    severityHelp = mapOf(ClaimSeverity.ALTA to "Cable suelto o columna caída"),
    descriptionHint = "¿Está apagada, parpadea o encendida de día?",
)
val BACHE = ClaimType(2, "BACHE", "Bache")
val RUIDOS =
    ClaimType(7, "RUIDOS", "Ruidos molestos", allowedSeverities = setOf(ClaimSeverity.BAJA, ClaimSeverity.MEDIA))

val CREATED: Instant = Instant.parse("2026-12-15T12:00:00Z")

fun claim(
    id: String = "c1",
    status: ClaimStatus = ClaimStatus.ASIGNADO,
    syncState: SyncState = SyncState.SENT,
    isMine: Boolean = true,
) = Claim(
    id = id,
    code = if (syncState == SyncState.SENT) "R-2026-000123" else null,
    typeName = "Bache",
    status = status,
    severity = ClaimSeverity.MEDIA,
    reportedSeverity = ClaimSeverity.MEDIA,
    description = "Pozo en la esquina",
    areaName = "Obras Públicas",
    createdAt = CREATED,
    dueAt = if (syncState == SyncState.SENT) CREATED.plusSeconds(864_000) else null,
    isMine = isMine,
    syncState = syncState,
)

class FakeClaimTypesRepository(types: List<ClaimType> = listOf(LUMINARIA, BACHE, RUIDOS)) : ClaimTypesRepository {
    val types = MutableStateFlow(types)
    var result: Result<Unit> = Result.success(Unit)
    override fun observeTypes(): Flow<List<ClaimType>> = types
    override suspend fun refresh() = result
}

class FakeClaimsRepository :
    ClaimsRepository,
    ResolvedClaimRepository {
    val claims = MutableStateFlow<List<Claim>>(emptyList())
    val enqueued = mutableListOf<ClaimDraft>()
    val joined = mutableListOf<Pair<String, ClaimSeverity?>>()
    val retried = mutableListOf<String>()
    val discarded = mutableListOf<String>()
    var refreshResult: Result<Unit> = Result.success(Unit)
    var nearby: Result<NearbyClaim?> = Result.success(null)
    var joinResult: Result<Unit> = Result.success(Unit)
    var nearbyCalls = 0

    override fun observeClaims(): Flow<List<Claim>> = claims
    override fun observeClaim(id: String): Flow<Claim?> = claims.map { list -> list.find { it.id == id } }
    override suspend fun refresh() = refreshResult
    override suspend fun enqueue(draft: ClaimDraft): String {
        enqueued += draft
        return draft.localId
    }
    override suspend fun findNearby(typeId: Int, point: GeoPoint): Result<NearbyClaim?> {
        nearbyCalls++
        return nearby
    }
    override suspend fun join(claimId: String, severity: ClaimSeverity?): Result<Unit> {
        joined += claimId to severity
        return joinResult
    }
    override suspend fun retry(id: String) {
        retried += id
    }
    override suspend fun discard(id: String) {
        discarded += id
        claims.value = claims.value.filterNot { it.id == id }
    }

    val rated = mutableListOf<Triple<String, Int, String?>>()
    val reopened = mutableListOf<Pair<String, String?>>()
    var actionResult: Result<Unit> = Result.success(Unit)
    var photos: Result<ClaimPhotos> = Result.success(ClaimPhotos(emptyList(), emptyList()))

    override suspend fun rate(id: String, rating: Int, comment: String?): Result<Unit> {
        rated += Triple(id, rating, comment)
        return actionResult
    }

    override suspend fun reopen(id: String, reason: String?): Result<Unit> {
        reopened += id to reason
        return actionResult
    }

    override suspend fun photos(id: String): Result<ClaimPhotos> = photos
}

class FakeConsentStore(accepted: Boolean = false) : ConsentStore {
    val state = MutableStateFlow(accepted)
    override val accepted: Flow<Boolean> = state

    override suspend fun accept() {
        state.value = true
    }

    override suspend fun clear() {
        state.value = false
    }
}

class FakePhotoStore : PhotoStore {
    val deleted = mutableListOf<LocalPhoto>()
    var fail = false
    private var next = 1
    override suspend fun import(source: String): Result<LocalPhoto> =
        if (fail) Result.failure(AppError.Unknown()) else Result.success(LocalPhoto("/fotos/${next++}.jpg"))
    override suspend fun delete(photo: LocalPhoto) {
        deleted += photo
    }
}

class FakeLocationProvider(
    var result: Result<DeviceLocation> = Result.success(DeviceLocation(-31.3702, -64.5175, 12f)),
) : LocationProvider {
    override suspend fun current() = result
}

class FakeGeocoder(var address: String? = "Av. Los Pinos 120") : ReverseGeocoder {
    val calls = mutableListOf<Pair<Double, Double>>()
    override suspend fun address(latitude: Double, longitude: Double): String? {
        calls += latitude to longitude
        return address
    }
}

val NEARBY = NearbyClaim(
    id = "c9",
    code = "R-2026-000009",
    status = ClaimStatus.ASIGNADO,
    severity = ClaimSeverity.ALTA,
    followers = 2,
    distanceMeters = 23.4,
    isMine = false,
    isFollowing = false,
)
