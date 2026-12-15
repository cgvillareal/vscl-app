package ar.gob.santacruzdellago.vscl.scraper.normalize

import java.net.URI

/** Clasifica y canoniza los enlaces de contacto de una ficha. */
object Links {

    enum class Kind { PHONE, WHATSAPP, MAPS, INSTAGRAM, FACEBOOK, EMAIL, WEBSITE, IGNORED }

    private val OWN_HOSTS = setOf("santacruzdellago.gob.ar", "gmpg.org")

    fun kindOf(href: String): Kind {
        val value = href.trim()
        val host = hostOf(value)
        return when {
            value.startsWith("tel:", ignoreCase = true) -> Kind.PHONE
            value.startsWith("mailto:", ignoreCase = true) -> Kind.EMAIL
            host == null -> Kind.IGNORED
            host == "wa.me" || host.endsWith("whatsapp.com") -> Kind.WHATSAPP
            host == "maps.app.goo.gl" || host == "goo.gl" || value.contains("google.com/maps") -> Kind.MAPS
            host.endsWith("instagram.com") -> Kind.INSTAGRAM
            host.endsWith("facebook.com") -> Kind.FACEBOOK
            OWN_HOSTS.any { host.endsWith(it) } -> Kind.IGNORED
            else -> Kind.WEBSITE
        }
    }

    /** Número dentro de `wa.me/3541…` o `api.whatsapp.com/send?phone=…`; null si está vacío. */
    fun whatsappNumber(href: String): String? {
        val uri = runCatching { URI(href.trim()) }.getOrNull() ?: return null
        val fromQuery = uri.rawQuery?.split('&')
            ?.firstOrNull { it.startsWith("phone=") }
            ?.substringAfter('=')
        return (fromQuery ?: uri.path?.trim('/')).takeUnless { it.isNullOrBlank() }
    }

    /** Clave para comparar redes entre fichas: sin esquema, `www.`, `m.`, barra final ni mayúsculas. */
    fun canonical(href: String): String = href.trim()
        .lowercase()
        .substringBefore('#')
        .replace(Regex("^https?://"), "")
        .replace(Regex("^(www|m)\\."), "")
        .trimEnd('/')

    private fun hostOf(href: String): String? = runCatching { URI(href).host?.lowercase() }
        .getOrNull()
        ?.removePrefix("www.")
}
