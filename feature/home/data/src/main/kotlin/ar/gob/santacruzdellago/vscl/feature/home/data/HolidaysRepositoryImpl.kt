package ar.gob.santacruzdellago.vscl.feature.home.data

import ar.gob.santacruzdellago.vscl.core.database.dao.HolidayDao
import ar.gob.santacruzdellago.vscl.core.database.entity.HolidayEntity
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import ar.gob.santacruzdellago.vscl.core.network.safeRequest
import ar.gob.santacruzdellago.vscl.feature.home.domain.Holiday
import ar.gob.santacruzdellago.vscl.feature.home.domain.HolidayType
import ar.gob.santacruzdellago.vscl.feature.home.domain.HolidaysRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
internal data class HolidayDto(val fecha: String, val tipo: String, val nombre: String)

/** Feriados nacionales de ArgentinaDatos (API comunitaria, sin clave); se cachean por año. */
internal class HolidaysRepositoryImpl(
    private val client: HttpClient,
    private val config: NetworkConfig,
    private val dao: HolidayDao,
) : HolidaysRepository {

    override fun observeFrom(date: LocalDate): Flow<List<Holiday>> = dao.observeFrom(date.toString()).map { list ->
        list.map { Holiday(LocalDate.parse(it.date), it.name, it.type.toHolidayType()) }
    }

    override suspend fun ensureYear(year: Int): Result<Unit> = safeRequest {
        if (dao.countByYear(year) > 0) return@safeRequest
        val holidays = client.get("${config.holidaysBaseUrl}feriados/$year").body<List<HolidayDto>>()
        dao.replaceYear(year, holidays.map { HolidayEntity(it.fecha, year, it.nombre, it.tipo) })
    }

    private fun String.toHolidayType(): HolidayType =
        HolidayType.entries.firstOrNull { it.name.equals(this, ignoreCase = true) } ?: HolidayType.OTRO
}
