package ar.gob.santacruzdellago.vscl.core.testing.dao

import ar.gob.santacruzdellago.vscl.core.database.dao.ClaimDao
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEventEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimPhotoEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimTypeEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Cola y caché de reclamos en memoria, con la misma semántica que [ClaimDao]. */
@Suppress("TooManyFunctions")
class FakeClaimDao : ClaimDao {
    val types = MutableStateFlow<List<ClaimTypeEntity>>(emptyList())
    val claims = MutableStateFlow<Map<String, ClaimEntity>>(emptyMap())
    val photos = MutableStateFlow<List<ClaimPhotoEntity>>(emptyList())
    val events = MutableStateFlow<List<ClaimEventEntity>>(emptyList())
    private var nextPhotoId = 1L

    override fun observeTypes(): Flow<List<ClaimTypeEntity>> = types.map { list -> list.sortedBy { it.sortOrder } }
    override suspend fun deleteTypes() {
        types.value = emptyList()
    }
    override suspend fun insertTypes(items: List<ClaimTypeEntity>) {
        types.value += items
    }
    override suspend fun replaceTypes(items: List<ClaimTypeEntity>) {
        types.value = items
    }

    override fun observeClaims(): Flow<List<ClaimEntity>> =
        claims.map { map -> map.values.sortedByDescending { it.createdAt } }
    override fun observeClaim(id: String): Flow<ClaimEntity?> = claims.map { it[id] }
    override fun observeEvents(claimId: String): Flow<List<ClaimEventEntity>> =
        events.map { list -> list.filter { it.claimId == claimId }.sortedWith(compareBy({ it.createdAt }, { it.id })) }
    override fun observePhotos(claimId: String): Flow<List<ClaimPhotoEntity>> =
        photos.map { list -> list.filter { it.claimId == claimId }.sortedBy { it.position } }

    override suspend fun pending(): List<ClaimEntity> =
        claims.value.values.filter { it.syncState == "PENDING" }.sortedBy { it.createdAt }
    override suspend fun sent(): List<ClaimEntity> = claims.value.values.filter { it.syncState == "SENT" }
    override suspend fun photos(claimId: String): List<ClaimPhotoEntity> =
        photos.value.filter { it.claimId == claimId }.sortedBy { it.position }

    override suspend fun insertClaim(claim: ClaimEntity) {
        check(claim.id !in claims.value) { "id repetido: ${claim.id}" }
        claims.value += claim.id to claim
    }
    override suspend fun insertPhotos(photos: List<ClaimPhotoEntity>) {
        this.photos.value += photos.map { if (it.id == 0L) it.copy(id = nextPhotoId++) else it }
    }
    override suspend fun enqueue(claim: ClaimEntity, photos: List<ClaimPhotoEntity>) {
        insertClaim(claim)
        insertPhotos(photos)
    }

    override suspend fun setRemotePath(photoId: Long, remotePath: String?) {
        photos.value = photos.value.map { if (it.id == photoId) it.copy(remotePath = remotePath) else it }
    }
    override suspend fun clearRemotePaths(claimId: String) {
        photos.value = photos.value.map { if (it.claimId == claimId) it.copy(remotePath = null) else it }
    }

    override suspend fun markSent(id: String, code: String, status: String, areaName: String?, dueAt: Long?) =
        update(id) {
            it.copy(
                syncState = "SENT",
                rejection = null,
                code = code,
                status = status,
                areaName = areaName,
                dueAt = dueAt,
            )
        }
    override suspend fun markFailed(id: String, rejection: String) = update(id) {
        it.copy(syncState = "FAILED", rejection = rejection)
    }
    override suspend fun markPending(id: String) = update(id) { it.copy(syncState = "PENDING", rejection = null) }
    override suspend fun delete(id: String) {
        claims.value -= id
        photos.value = photos.value.filterNot { it.claimId == id }
        events.value = events.value.filterNot { it.claimId == id }
    }

    override suspend fun upsertClaims(claims: List<ClaimEntity>) {
        this.claims.value += claims.associateBy { it.id }
    }
    override suspend fun deleteSentExcept(keep: List<String>) {
        claims.value.values.filter { it.syncState == "SENT" && !it.isMine && it.id !in keep }.forEach { delete(it.id) }
    }
    override suspend fun deleteEvents(claimIds: List<String>) {
        events.value = events.value.filterNot { it.claimId in claimIds }
    }
    override suspend fun insertEvents(events: List<ClaimEventEntity>) {
        val ids = events.map { it.id }.toSet()
        this.events.value = this.events.value.filterNot { it.id in ids } + events
    }
    override suspend fun replaceSent(claims: List<ClaimEntity>, events: List<ClaimEventEntity>) {
        deleteSentExcept(claims.map { it.id })
        upsertClaims(claims)
        deleteEvents(claims.map { it.id })
        insertEvents(events)
    }

    private fun update(id: String, transform: (ClaimEntity) -> ClaimEntity) {
        claims.value[id]?.let { claims.value += id to transform(it) }
    }

    override suspend fun allPhotos(): List<ClaimPhotoEntity> = photos.value

    override suspend fun deleteAllClaims() {
        claims.value = emptyMap()
        photos.value = emptyList()
        events.value = emptyList()
    }
}
