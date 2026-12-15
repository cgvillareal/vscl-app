plugins {
    alias(libs.plugins.vscl.android.library)
    alias(libs.plugins.kotlin.serialization)
}

// Datos de reclamos: Supabase (Auth anónimo, PostgREST, Storage), Room y WorkManager.
dependencies {
    api(projects.core.claims.domain)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
}
