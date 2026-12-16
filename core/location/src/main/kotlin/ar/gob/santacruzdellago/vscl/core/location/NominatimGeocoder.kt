package ar.gob.santacruzdellago.vscl.core.location

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Geocodificación inversa con Nominatim (OSM). Respeta su política de uso: como máximo una consulta
 * por segundo, User-Agent propio (lo pone el HttpClient) y caché por punto redondeado a ~10 m.
 */
class NominatimGeocoder(
    private val client: HttpClient,
    private val baseUrl: String = BASE_URL,
    private val now: () -> Long = System::currentTimeMillis,
) : ReverseGeocoder {

    private val mutex = Mutex()
    private val cache = object : LinkedHashMap<String, String?>(CACHE_SIZE, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String?>) = size > CACHE_SIZE
    }
    private var lastRequestAt = Long.MIN_VALUE / 2

    @Suppress("TooGenericExceptionCaught") // sin dirección el formulario sigue: se muestran las coordenadas
    override suspend fun address(latitude: Double, longitude: Double): String? = mutex.withLock {
        val key = String.format(Locale.ROOT, "%.4f,%.4f", latitude, longitude)
        if (cache.containsKey(key)) return@withLock cache[key]
        val wait = lastRequestAt + MIN_INTERVAL_MS - now()
        if (wait > 0) delay(wait)
        lastRequestAt = now()
        try {
            val response: ReverseDto = client.get("${baseUrl}reverse") {
                parameter("format", "jsonv2")
                parameter("lat", latitude)
                parameter("lon", longitude)
                parameter("zoom", STREET_ZOOM)
                parameter("addressdetails", 1)
                parameter("accept-language", "es")
            }.body()
            response.format().also { cache[key] = it }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    @Serializable
    internal data class ReverseDto(
        @SerialName("display_name") val displayName: String? = null,
        val address: AddressDto? = null,
    ) {
        /** “Calle 123” si hay calle; si no, las dos primeras partes del nombre completo. */
        fun format(): String? {
            val road = address?.road
            return when {
                road != null -> listOfNotNull(road, address.houseNumber).joinToString(" ")
                displayName != null -> displayName.split(", ").take(2).joinToString(", ")
                else -> null
            }
        }
    }

    @Serializable
    internal data class AddressDto(
        val road: String? = null,
        @SerialName("house_number") val houseNumber: String? = null,
    )

    companion object {
        const val BASE_URL = "https://nominatim.openstreetmap.org/"
        private const val MIN_INTERVAL_MS = 1_000L
        private const val CACHE_SIZE = 64
        private const val LOAD_FACTOR = 0.75f
        private const val STREET_ZOOM = 18
    }
}
