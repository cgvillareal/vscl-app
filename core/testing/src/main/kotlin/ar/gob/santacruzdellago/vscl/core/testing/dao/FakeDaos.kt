package ar.gob.santacruzdellago.vscl.core.testing.dao

import ar.gob.santacruzdellago.vscl.core.database.dao.HolidayDao
import ar.gob.santacruzdellago.vscl.core.database.dao.ListingDao
import ar.gob.santacruzdellago.vscl.core.database.dao.NoticeDao
import ar.gob.santacruzdellago.vscl.core.database.dao.OrdinanceDao
import ar.gob.santacruzdellago.vscl.core.database.dao.ServiceDao
import ar.gob.santacruzdellago.vscl.core.database.dao.SyncMetadataDao
import ar.gob.santacruzdellago.vscl.core.database.dao.WeatherDao
import ar.gob.santacruzdellago.vscl.core.database.entity.HolidayEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ListingEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.NoticeEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.OrdinanceEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ServiceEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.WeatherEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** DAOs en memoria para probar repositorios sin Room ni Robolectric. */
class FakeSyncMetadataDao : SyncMetadataDao {
    val rows = MutableStateFlow<Map<String, SyncMetadataEntity>>(emptyMap())
    override suspend fun get(resource: String) = rows.value[resource]
    override fun observe(resource: String): Flow<SyncMetadataEntity?> = rows.map { it[resource] }
    override suspend fun upsert(metadata: SyncMetadataEntity) {
        rows.value += metadata.resource to metadata
    }
}

class FakeServiceDao : ServiceDao {
    val rows = MutableStateFlow<List<ServiceEntity>>(emptyList())
    override fun observeAll(): Flow<List<ServiceEntity>> = rows.map { list -> list.sortedBy { it.position } }
    override suspend fun insertAll(items: List<ServiceEntity>) {
        rows.value += items
    }
    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
    override suspend fun replaceAll(items: List<ServiceEntity>) {
        rows.value = items
    }
}

class FakeNoticeDao : NoticeDao {
    val rows = MutableStateFlow<List<NoticeEntity>>(emptyList())
    override fun observeAll(): Flow<List<NoticeEntity>> = rows.map { list -> list.sortedBy { it.position } }
    override fun observeById(id: String): Flow<NoticeEntity?> = rows.map { list -> list.find { it.id == id } }
    override suspend fun insertAll(items: List<NoticeEntity>) {
        rows.value += items
    }
    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
    override suspend fun replaceAll(items: List<NoticeEntity>) {
        rows.value = items
    }
}

class FakeWeatherDao : WeatherDao {
    val row = MutableStateFlow<WeatherEntity?>(null)
    override fun observe(): Flow<WeatherEntity?> = row
    override suspend fun upsert(weather: WeatherEntity) {
        row.value = weather
    }
}

class FakeHolidayDao : HolidayDao {
    val rows = MutableStateFlow<List<HolidayEntity>>(emptyList())
    override fun observeFrom(date: String): Flow<List<HolidayEntity>> =
        rows.map { list -> list.filter { it.date >= date }.sortedBy { it.date } }
    override suspend fun countByYear(year: Int) = rows.value.count { it.year == year }
    override suspend fun insertAll(holidays: List<HolidayEntity>) {
        rows.value += holidays
    }
    override suspend fun deleteYear(year: Int) {
        rows.value = rows.value.filterNot { it.year == year }
    }
    override suspend fun replaceYear(year: Int, holidays: List<HolidayEntity>) {
        deleteYear(year)
        insertAll(holidays)
    }
}

class FakeListingDao : ListingDao {
    val rows = MutableStateFlow<List<ListingEntity>>(emptyList())
    override fun observeByType(type: String): Flow<List<ListingEntity>> =
        rows.map { list -> list.filter { it.type == type }.sortedBy { it.position } }
    override fun observeById(id: String): Flow<ListingEntity?> = rows.map { list -> list.find { it.id == id } }
    override fun observeLocated(): Flow<List<ListingEntity>> = rows.map { list ->
        list.filter { it.lat != null && it.lng != null }.sortedWith(compareBy({ it.type }, { it.position }))
    }
    override suspend fun insertAll(items: List<ListingEntity>) {
        rows.value += items
    }
    override suspend fun deleteByType(type: String) {
        rows.value = rows.value.filterNot { it.type == type }
    }
    override suspend fun replaceType(type: String, items: List<ListingEntity>) {
        rows.value = rows.value.filterNot { it.type == type } + items
    }
}

/**
 * Imita la búsqueda FTS: cada término de [OrdinanceDao.search] es un prefijo (`"poda*"`) que debe
 * aparecer al comienzo de alguna palabra del título, sin distinguir mayúsculas ni tildes.
 */
class FakeOrdinanceDao : OrdinanceDao {
    val rows = MutableStateFlow<List<OrdinanceEntity>>(emptyList())
    private val order = compareByDescending<OrdinanceEntity> {
        it.year
    }.thenByDescending { it.number }.thenBy { it.suffix.orEmpty() }

    override fun observe(year: Int?): Flow<List<OrdinanceEntity>> =
        rows.map { list -> list.filter { year == null || it.year == year }.sortedWith(order) }
    override fun search(match: String, year: Int?): Flow<List<OrdinanceEntity>> = observe(year).map { list ->
        val prefixes = match.split(' ').filter(String::isNotBlank).map { fold(it.trim('"').removeSuffix("*")) }
        list.filter { ordinance ->
            val words = fold(ordinance.title).split(Regex("[^\\p{L}\\p{N}]+"))
            prefixes.all { prefix -> words.any { it.startsWith(prefix) } }
        }
    }
    override fun observeByNumber(number: Int, year: Int?): Flow<List<OrdinanceEntity>> =
        observe(year).map { list -> list.filter { it.number == number } }
    override fun observeYears(): Flow<List<Int>> = rows.map { list ->
        list.map { it.year }.distinct().sortedDescending()
    }
    override suspend fun insertAll(items: List<OrdinanceEntity>) {
        rows.value += items
    }
    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
    override suspend fun replaceAll(items: List<OrdinanceEntity>) {
        rows.value = items
    }

    private fun fold(text: String): String =
        java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
}
