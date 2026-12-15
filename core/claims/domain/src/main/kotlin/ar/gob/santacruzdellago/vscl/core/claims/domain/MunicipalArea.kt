package ar.gob.santacruzdellago.vscl.core.claims.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zona de la localidad. El ejido municipal real no está publicado: hasta tenerlo se usa un radio
 * alrededor del centro, solo para avisar antes de enviar (el servidor rechaza a más de 15 km).
 */
object MunicipalArea {
    val CENTER = GeoPoint(-31.3702739, -64.5175231)
    const val RADIUS_METERS = 6_000.0
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun contains(point: GeoPoint): Boolean = distanceMeters(CENTER, point) <= RADIUS_METERS

    /** Haversine: suficiente para distancias de pocos kilómetros. */
    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val h =
            sin(dLat / 2).pow(2) +
                cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(h))
    }
}
