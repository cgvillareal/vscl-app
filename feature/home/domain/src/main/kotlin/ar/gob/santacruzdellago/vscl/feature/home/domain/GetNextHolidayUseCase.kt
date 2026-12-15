package ar.gob.santacruzdellago.vscl.feature.home.domain

import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** El próximo feriado desde hoy (incluido). */
class GetNextHolidayUseCase(private val repository: HolidaysRepository, private val clock: Clock) {
    operator fun invoke(): Flow<Holiday?> = repository.observeFrom(LocalDate.now(clock)).map { it.firstOrNull() }

    /** Este año y el siguiente, para que en diciembre ya aparezca el 1 de enero. */
    suspend fun refresh(): Result<Unit> {
        val year = LocalDate.now(clock).year
        val current = repository.ensureYear(year)
        repository.ensureYear(year + 1) // puede no estar publicado todavía: no es un error para el usuario
        return current
    }
}
