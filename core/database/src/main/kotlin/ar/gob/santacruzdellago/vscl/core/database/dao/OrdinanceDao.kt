package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import ar.gob.santacruzdellago.vscl.core.database.entity.OrdinanceEntity
import kotlinx.coroutines.flow.Flow

/** En todas las consultas, `year = null` significa “todos los años”. Orden: más nuevas primero. */
@Dao
interface OrdinanceDao {

    @Query("SELECT * FROM ordinances WHERE (:year IS NULL OR year = :year) ORDER BY year DESC, number DESC, suffix")
    fun observe(year: Int?): Flow<List<OrdinanceEntity>>

    /** [match] es una expresión FTS (`poda* arbol*`): la arma el repositorio, nunca el texto crudo del usuario. */
    @Query(
        """
        SELECT ordinances.* FROM ordinances
        JOIN ordinances_fts ON ordinances.rowid = ordinances_fts.rowid
        WHERE ordinances_fts MATCH :match AND (:year IS NULL OR ordinances.year = :year)
        ORDER BY ordinances.year DESC, ordinances.number DESC, ordinances.suffix
        """,
    )
    fun search(match: String, year: Int?): Flow<List<OrdinanceEntity>>

    @Query(
        """
        SELECT * FROM ordinances WHERE number = :number AND (:year IS NULL OR year = :year)
        ORDER BY year DESC, suffix
        """,
    )
    fun observeByNumber(number: Int, year: Int?): Flow<List<OrdinanceEntity>>

    @Query("SELECT DISTINCT year FROM ordinances ORDER BY year DESC")
    fun observeYears(): Flow<List<Int>>

    @Insert
    suspend fun insertAll(items: List<OrdinanceEntity>)

    @Query("DELETE FROM ordinances")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<OrdinanceEntity>) {
        deleteAll()
        insertAll(items)
    }
}
