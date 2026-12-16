plugins {
    alias(libs.plugins.vscl.android.library)
    alias(libs.plugins.kotlin.serialization)
}

// Datos de reclamos: Supabase (Auth anónimo, PostgREST, Storage) con Ktor, Room y WorkManager.
dependencies {
    api(projects.core.claims.domain)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.notifications)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    testImplementation(projects.core.testing)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.work.testing)
}
