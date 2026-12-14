package ar.gob.santacruzdellago.vscl.core.network

/**
 * URLs y User-Agent de la app. El JSON lo publica `tools/scraper` en GitHub Pages.
 * Nominatim exige un User-Agent propio que identifique a la app.
 */
data class NetworkConfig(val dataBaseUrl: String = DATA_BASE_URL, val userAgent: String = USER_AGENT) {
    companion object {
        const val DATA_BASE_URL = "https://cgvillareal.github.io/vscl-app/"
        const val USER_AGENT = "VSCL-App/0.1 (+https://github.com/cgvillareal/vscl-app)"
    }
}
