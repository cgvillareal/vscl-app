package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import ar.gob.santacruzdellago.vscl.core.database.entity.NoticeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoticeDao {

    @Query("SELECT * FROM notices ORDER BY position")
    fun observeAll(): Flow<List<NoticeEntity>>

    @Query("SELECT * FROM notices WHERE id = :id")
    fun observeById(id: String): Flow<NoticeEntity?>

    @Insert
    suspend fun insertAll(items: List<NoticeEntity>)

    @Query("DELETE FROM notices")
    suspend fun deleteAll()

    /** Reemplaza todo en una transacción: la UI nunca ve la tabla vacía a mitad de camino. */
    @Transaction
    suspend fun replaceAll(items: List<NoticeEntity>) {
        deleteAll()
        insertAll(items)
    }
}
