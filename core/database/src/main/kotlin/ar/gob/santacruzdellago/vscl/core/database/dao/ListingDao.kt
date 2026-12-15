package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import ar.gob.santacruzdellago.vscl.core.database.entity.ListingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ListingDao {

    @Query("SELECT * FROM listings WHERE type = :type ORDER BY position")
    fun observeByType(type: String): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id")
    fun observeById(id: String): Flow<ListingEntity?>

    /** Solo las fichas con coordenadas, para el mapa. */
    @Query("SELECT * FROM listings WHERE lat IS NOT NULL AND lng IS NOT NULL ORDER BY type, position")
    fun observeLocated(): Flow<List<ListingEntity>>

    @Insert
    suspend fun insertAll(items: List<ListingEntity>)

    @Query("DELETE FROM listings WHERE type = :type")
    suspend fun deleteByType(type: String)

    /** Reemplaza las fichas de un tipo en una transacción (cada JSON se sincroniza por separado). */
    @Transaction
    suspend fun replaceType(type: String, items: List<ListingEntity>) {
        deleteByType(type)
        insertAll(items)
    }
}
