package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import ar.gob.santacruzdellago.vscl.core.database.entity.ServiceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceDao {

    @Query("SELECT * FROM services ORDER BY position")
    fun observeAll(): Flow<List<ServiceEntity>>

    @Insert
    suspend fun insertAll(items: List<ServiceEntity>)

    @Query("DELETE FROM services")
    suspend fun deleteAll()

    /** Reemplaza todo en una transacción: la UI nunca ve la tabla vacía a mitad de camino. */
    @Transaction
    suspend fun replaceAll(items: List<ServiceEntity>) {
        deleteAll()
        insertAll(items)
    }
}
