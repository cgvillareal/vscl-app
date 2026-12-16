package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import ar.gob.santacruzdellago.vscl.core.database.entity.HolidayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HolidayDao {

    /** Feriados desde [date] (inclusive), en orden. */
    @Query("SELECT * FROM holidays WHERE date >= :date ORDER BY date")
    fun observeFrom(date: String): Flow<List<HolidayEntity>>

    @Query("SELECT COUNT(*) FROM holidays WHERE year = :year")
    suspend fun countByYear(year: Int): Int

    @Insert
    suspend fun insertAll(holidays: List<HolidayEntity>)

    @Query("DELETE FROM holidays WHERE year = :year")
    suspend fun deleteYear(year: Int)

    @Transaction
    suspend fun replaceYear(year: Int, holidays: List<HolidayEntity>) {
        deleteYear(year)
        insertAll(holidays)
    }
}
