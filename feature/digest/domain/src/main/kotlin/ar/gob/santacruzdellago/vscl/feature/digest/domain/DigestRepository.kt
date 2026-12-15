package ar.gob.santacruzdellago.vscl.feature.digest.domain

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface DigestRepository {
    /** [year] null = todos los años. */
    fun observe(query: DigestQuery, year: Int?): Flow<List<Ordinance>>

    fun observeYears(): Flow<List<Int>>

    /** Fecha de la versión publicada que está guardada; null si nunca se descargó. */
    fun observeUpdatedOn(): Flow<LocalDate?>

    suspend fun refresh(): Result<Unit>
}
