package ar.gob.santacruzdellago.vscl.core.location

/** Posición del teléfono con su precisión en metros. */
data class DeviceLocation(val latitude: Double, val longitude: Double, val accuracyMeters: Float?)

interface LocationProvider {
    /** Posición actual. Requiere el permiso de ubicación, que pide la pantalla antes de llamar. */
    suspend fun current(): Result<DeviceLocation>
}

/** Dirección aproximada de un punto (“Av. Los Pinos 120”), o null si no se pudo resolver. */
fun interface ReverseGeocoder {
    suspend fun address(latitude: Double, longitude: Double): String?
}
