package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import ar.gob.santacruzdellago.vscl.core.database.entity.WeatherEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM weather WHERE id = 1")
    fun observe(): Flow<WeatherEntity?>

    @Upsert
    suspend fun upsert(weather: WeatherEntity)
}
