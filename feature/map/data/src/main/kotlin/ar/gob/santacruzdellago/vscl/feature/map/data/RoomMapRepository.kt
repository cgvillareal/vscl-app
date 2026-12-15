package ar.gob.santacruzdellago.vscl.feature.map.data

import ar.gob.santacruzdellago.vscl.core.database.dao.ListingDao
import ar.gob.santacruzdellago.vscl.core.database.entity.ListingEntity
import ar.gob.santacruzdellago.vscl.feature.map.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapRepository
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Lee las fichas de turismo desde Room; no conoce al feature de turismo, solo la tabla compartida. */
internal class RoomMapRepository(private val listingDao: ListingDao) : MapRepository {

    override fun observePoints(): Flow<List<MapPoint>> =
        listingDao.observeLocated().map { list -> list.mapNotNull { it.toMapPoint() } }

    private fun ListingEntity.toMapPoint(): MapPoint? {
        val kind = PlaceKind.entries.firstOrNull { it.name == type }
        val latitude = lat
        val longitude = lng
        if (kind == null || latitude == null || longitude == null) return null
        val detail = categories.split(ListingEntity.SEPARATOR).filter(String::isNotBlank).joinToString(" · ")
        return MapPoint(id, name, kind, GeoPoint(latitude, longitude), detail)
    }
}
