package ar.gob.santacruzdellago.vscl.feature.home.domain

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    /** Último clima guardado; null si nunca se pudo descargar. */
    fun observeCurrent(): Flow<CurrentWeather?>

    suspend fun refresh(): Result<Unit>
}

interface HolidaysRepository {
    fun observeFrom(date: LocalDate): Flow<List<Holiday>>

    /** Descarga los feriados de [year] si todavía no están guardados (cambian muy poco). */
    suspend fun ensureYear(year: Int): Result<Unit>
}
