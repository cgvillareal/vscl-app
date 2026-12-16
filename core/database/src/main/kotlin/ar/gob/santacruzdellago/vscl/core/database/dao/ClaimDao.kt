package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEventEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimPhotoEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimTypeEntity
import kotlinx.coroutines.flow.Flow

/** Cola y caché de reclamos. Las consultas son chicas y van juntas porque varias corren en una misma transacción. */
@Suppress("TooManyFunctions")
@Dao
interface ClaimDao {

    @Query("SELECT * FROM claim_types ORDER BY sortOrder")
    fun observeTypes(): Flow<List<ClaimTypeEntity>>

    @Query("DELETE FROM claim_types")
    suspend fun deleteTypes()

    @Insert
    suspend fun insertTypes(items: List<ClaimTypeEntity>)

    @Transaction
    suspend fun replaceTypes(items: List<ClaimTypeEntity>) {
        deleteTypes()
        insertTypes(items)
    }

    @Query("SELECT * FROM claims ORDER BY createdAt DESC")
    fun observeClaims(): Flow<List<ClaimEntity>>

    @Query("SELECT * FROM claims WHERE id = :id")
    fun observeClaim(id: String): Flow<ClaimEntity?>

    @Query("SELECT * FROM claim_events WHERE claimId = :claimId ORDER BY createdAt, id")
    fun observeEvents(claimId: String): Flow<List<ClaimEventEntity>>

    @Query("SELECT * FROM claim_photos WHERE claimId = :claimId ORDER BY position")
    fun observePhotos(claimId: String): Flow<List<ClaimPhotoEntity>>

    @Query("SELECT * FROM claims WHERE syncState = 'PENDING' ORDER BY createdAt")
    suspend fun pending(): List<ClaimEntity>

    @Query("SELECT * FROM claims WHERE syncState = 'SENT'")
    suspend fun sent(): List<ClaimEntity>

    @Query("SELECT * FROM claim_photos WHERE claimId = :claimId ORDER BY position")
    suspend fun photos(claimId: String): List<ClaimPhotoEntity>

    @Insert
    suspend fun insertClaim(claim: ClaimEntity)

    @Insert
    suspend fun insertPhotos(photos: List<ClaimPhotoEntity>)

    /** Guarda un reclamo nuevo con sus fotos en la cola local. */
    @Transaction
    suspend fun enqueue(claim: ClaimEntity, photos: List<ClaimPhotoEntity>) {
        insertClaim(claim)
        insertPhotos(photos)
    }

    @Query("UPDATE claim_photos SET remotePath = :remotePath WHERE id = :photoId")
    suspend fun setRemotePath(photoId: Long, remotePath: String?)

    @Query("UPDATE claim_photos SET remotePath = NULL WHERE claimId = :claimId")
    suspend fun clearRemotePaths(claimId: String)

    @Query(
        "UPDATE claims SET syncState = 'SENT', rejection = NULL, code = :code, status = :status, " +
            "areaName = :areaName, dueAt = :dueAt WHERE id = :id",
    )
    suspend fun markSent(id: String, code: String, status: String, areaName: String?, dueAt: Long?)

    @Query("UPDATE claims SET syncState = 'FAILED', rejection = :rejection WHERE id = :id")
    suspend fun markFailed(id: String, rejection: String)

    @Query("UPDATE claims SET syncState = 'PENDING', rejection = NULL WHERE id = :id")
    suspend fun markPending(id: String)

    @Query("DELETE FROM claims WHERE id = :id")
    suspend fun delete(id: String)

    /** Fotos de todos los reclamos (también las que esperan en la cola), para borrar los archivos. */
    @Query("SELECT * FROM claim_photos")
    suspend fun allPhotos(): List<ClaimPhotoEntity>

    /** Borra todos los reclamos del teléfono; fotos e historial caen en cascada. */
    @Query("DELETE FROM claims")
    suspend fun deleteAllClaims()

    @Upsert
    suspend fun upsertClaims(claims: List<ClaimEntity>)

    /** Solo los seguidos pueden desaparecer del servidor; los propios nunca se borran allá. */
    @Query("DELETE FROM claims WHERE syncState = 'SENT' AND isMine = 0 AND id NOT IN (:keep)")
    suspend fun deleteSentExcept(keep: List<String>)

    @Query("DELETE FROM claim_events WHERE claimId IN (:claimIds)")
    suspend fun deleteEvents(claimIds: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<ClaimEventEntity>)

    /**
     * Reemplaza lo enviado con lo que devuelve el servidor (propios y seguidos). No toca la cola:
     * los reclamos PENDING o FAILED siguen ahí hasta enviarse o descartarse.
     */
    @Transaction
    suspend fun replaceSent(claims: List<ClaimEntity>, events: List<ClaimEventEntity>) {
        deleteSentExcept(claims.map { it.id })
        upsertClaims(claims)
        deleteEvents(claims.map { it.id })
        insertEvents(events)
    }
}
