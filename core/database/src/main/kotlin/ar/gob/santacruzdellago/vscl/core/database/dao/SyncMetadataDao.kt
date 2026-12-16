package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncMetadataDao {

    @Query("SELECT * FROM sync_metadata WHERE resource = :resource")
    suspend fun get(resource: String): SyncMetadataEntity?

    @Query("SELECT * FROM sync_metadata WHERE resource = :resource")
    fun observe(resource: String): Flow<SyncMetadataEntity?>

    @Upsert
    suspend fun upsert(metadata: SyncMetadataEntity)
}
