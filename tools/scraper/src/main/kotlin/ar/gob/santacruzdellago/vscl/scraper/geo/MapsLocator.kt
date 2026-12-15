package ar.gob.santacruzdellago.vscl.scraper.geo

import ar.gob.santacruzdellago.vscl.scraper.model.Listing
import ar.gob.santacruzdellago.vscl.scraper.model.ListingWarning
import java.net.URI
import java.net.URLDecoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** Devuelve el destino de una redirección (cabecera `Location`), sin seguirla. */
fun interface RedirectSource {
    fun redirectTarget(url: String): String?
}

class HttpRedirectSource(private val userAgent: String) : RedirectSource {
    private val client = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
        .build()

    override fun redirectTarget(url: String): String? {
        val request = HttpRequest.newBuilder(URI(url))
            .header("User-Agent", userAgent)
            .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .GET()
            .build()
        return client.send(
            request,
            HttpResponse.BodyHandlers.discarding(),
        ).headers().firstValue("Location").orElse(null)
    }

    private companion object {
        const val TIMEOUT_SECONDS = 15L
    }
}

data class LatLng(val lat: Double, val lng: Double)

/**
 * Coordenadas de las fichas para el mapa. Los enlaces del sitio son cortos (`maps.app.goo.gl/…`)
 * y redirigen a `google.com/maps/place/…` con el punto del lugar (`!3d<lat>!4d<lng>`) o el centro
 * de la vista (`@<lat>,<lng>`). Se lee solo la cabecera de la redirección: no se descarga Google Maps
 * ni se usa ninguna API con clave. Si no hay coordenadas válidas, la ficha queda fuera del mapa.
 */
class MapsLocator(private val redirects: RedirectSource, private val pause: () -> Unit = {}) {

    fun locate(listing: Listing): Listing {
        val url = listing.mapsUrl ?: return listing
        val point = try {
            coordinates(url) ?: redirects.redirectTarget(url)?.let(::coordinates).also { pause() }
        } catch (expected: java.io.IOException) {
            System.err.println("Aviso: no se pudo resolver ${listing.id}: ${expected.message}")
            null
        }
        return if (point != null) {
            listing.copy(lat = point.lat, lng = point.lng)
        } else {
            listing.copy(warnings = listing.warnings + ListingWarning.UNRESOLVED_LOCATION)
        }
    }

    companion object {
        private val PLACE = Regex("""!3d(-?\d+\.\d+)!4d(-?\d+\.\d+)""")
        private val VIEWPORT = Regex("""@(-?\d+\.\d+),(-?\d+\.\d+)""")
        private val QUERY = Regex("""[?&](?:q|query|ll)=(-?\d+\.\d+),\s*(-?\d+\.\d+)""")

        /** Zona de Villa Santa Cruz del Lago y alrededores: descarta coordenadas absurdas. */
        private val LAT_RANGE = -31.50..-31.25
        private val LNG_RANGE = -64.65..-64.40

        fun coordinates(url: String): LatLng? {
            val decoded = URLDecoder.decode(url, Charsets.UTF_8)
            val match = PLACE.find(decoded) ?: QUERY.find(decoded) ?: VIEWPORT.find(decoded) ?: return null
            val (lat, lng) = match.destructured
            return LatLng(lat.toDouble(), lng.toDouble()).takeIf { it.lat in LAT_RANGE && it.lng in LNG_RANGE }
        }
    }
}
