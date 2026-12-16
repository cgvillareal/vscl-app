package ar.gob.santacruzdellago.vscl.feature.map.domain

import kotlinx.coroutines.flow.Flow

enum class PlaceKind { ACCOMMODATION, GASTRONOMY }

data class GeoPoint(val latitude: Double, val longitude: Double)

/** Lugar con coordenadas. `detail` es el rubro (gastronomía) o vacío. */
data class MapPoint(
    val id: String,
    val name: String,
    val kind: PlaceKind,
    val location: GeoPoint,
    val detail: String = "",
)

interface MapRepository {
    /** Solo los lugares con coordenadas; los datos los descarga Turismo. */
    fun observePoints(): Flow<List<MapPoint>>
}
