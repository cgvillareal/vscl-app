package ar.gob.santacruzdellago.vscl.core.claims.data.remote

/**
 * Proyecto de Supabase. La URL y la clave pública (anon) salen de `local.properties` vía BuildConfig:
 * no se versionan. Sin configurar, los reclamos quedan en la cola local hasta que haya proyecto.
 */
data class SupabaseConfig(val url: String, val anonKey: String) {
    val isConfigured: Boolean get() = url.isNotBlank() && anonKey.isNotBlank()

    internal val baseUrl: String get() = url.trimEnd('/')
}
