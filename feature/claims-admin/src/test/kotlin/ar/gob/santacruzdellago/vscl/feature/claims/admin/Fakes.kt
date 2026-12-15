package ar.gob.santacruzdellago.vscl.feature.claims.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.PhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AdminClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.Area
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AreaPerformance
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimActionsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffDirectoryRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffMember
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffProfile
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffRole
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

val NOW: Instant = Instant.parse("2026-12-16T15:00:00Z")

val SUPERVISOR = StaffProfile("s1", "Sergio", StaffRole.SUPERVISOR, 3, "Obras Públicas")

fun inboxClaim(
    id: String = "c1",
    status: ClaimStatus = ClaimStatus.ASIGNADO,
    severity: ClaimSeverity = ClaimSeverity.MEDIA,
    confirmed: Boolean = true,
    dueAt: Instant? = NOW.plusSeconds(3 * 86_400L),
    firstResponseDueAt: Instant? = null,
    firstResponseAt: Instant? = NOW.minusSeconds(3_600),
    mitigationDueAt: Instant? = null,
    mitigatedAt: Instant? = null,
    followers: Int = 0,
    contact: String? = "3541 610200",
    assigneeName: String? = null,
) = InboxClaim(
    id = id, code = "R-2026-$id", typeId = 2, typeName = "Bache", areaId = 3, areaName = "Obras Públicas",
    status = status, severity = severity, reportedSeverity = severity, severityConfirmed = confirmed,
    description = "Pozo grande en la esquina", address = "Los Ceibos 80", reference = "Frente a la plaza",
    contact = contact, location = GeoPoint(-31.37, -64.52), assigneeId = assigneeName, assigneeName = assigneeName,
    createdAt = NOW.minusSeconds(86_400), firstResponseDueAt = firstResponseDueAt, firstResponseAt = firstResponseAt,
    dueAt = dueAt, mitigationDueAt = mitigationDueAt, mitigatedAt = mitigatedAt, resolvedAt = null,
    followers = followers, followersMaxSeverity = null,
)

class FakeStaffAuth(profile: StaffProfile? = SUPERVISOR) : StaffAuthRepository {
    val current = MutableStateFlow(profile)
    override val profile: Flow<StaffProfile?> = current
    var signInResult: Result<StaffProfile> = Result.success(SUPERVISOR)
    val signIns = mutableListOf<Pair<String, String>>()
    var signedOut = false

    override suspend fun signIn(email: String, password: String): Result<StaffProfile> {
        signIns += email to password
        return signInResult.onSuccess { current.value = it }
    }

    override suspend fun signOut() {
        signedOut = true
        current.value = null
    }

    override suspend fun refreshProfile(): Result<StaffProfile?> = Result.success(current.value)
}

class FakeAdminClaims : AdminClaimsRepository {
    val inbox = MutableStateFlow<List<InboxClaim>>(emptyList())
    var refreshResult: Result<Unit> = Result.success(Unit)
    var refreshes = 0
    var history: Result<List<StaffEvent>> = Result.success(emptyList())
    var photos: Result<List<ClaimPhoto>> = Result.success(emptyList())

    override fun observeInbox(): Flow<List<InboxClaim>> = inbox

    override suspend fun refreshInbox(): Result<Unit> {
        refreshes++
        return refreshResult
    }

    override fun observeClaim(id: String): Flow<InboxClaim?> = inbox.map { list -> list.find { it.id == id } }

    override suspend fun history(id: String) = history

    override suspend fun photos(id: String) = photos
}

class FakeActions : ClaimActionsRepository {
    val calls = mutableListOf<String>()
    var result: Result<Unit> = Result.success(Unit)

    override suspend fun changeStatus(
        id: String,
        target: ClaimStatus,
        publicNote: String?,
        internalNote: String?,
        areaId: Int?,
    ): Result<Unit> = record("status $id $target $publicNote $internalNote $areaId")

    override suspend fun setSeverity(id: String, severity: ClaimSeverity, reason: String?) =
        record("severity $id $severity $reason")

    override suspend fun assign(id: String, userId: String) = record("assign $id $userId")

    override suspend fun addNote(id: String, publicNote: String?, internalNote: String?) =
        record("note $id $publicNote $internalNote")

    override suspend fun markMitigated(id: String, photo: LocalPhoto, note: String?) =
        record("mitigated $id ${photo.path} $note")

    override suspend fun resolve(id: String, note: String, photo: LocalPhoto?) =
        record("resolve $id $note ${photo?.path}")

    private fun record(call: String): Result<Unit> {
        calls += call
        return result
    }
}

class FakeDirectory :
    StaffDirectoryRepository,
    DashboardRepository {
    var staff: Result<List<StaffMember>> = Result.success(listOf(StaffMember("a1", "Ana", StaffRole.AGENTE)))
    var areas: Result<List<Area>> = Result.success(listOf(Area(2, "Servicios Públicos"), Area(3, "Obras Públicas")))
    var performance: Result<List<AreaPerformance>> = Result.success(emptyList())
    val periods = mutableListOf<Pair<Instant, Instant>>()

    override suspend fun areaStaff(areaId: Int) = staff

    override suspend fun areas() = areas

    override suspend fun performance(from: Instant, to: Instant): Result<List<AreaPerformance>> {
        periods += from to to
        return performance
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
