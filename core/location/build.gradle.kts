plugins {
    alias(libs.plugins.vscl.android.library)
    alias(libs.plugins.kotlin.serialization)
}

// Ubicación del teléfono (Fused Location) y dirección aproximada (Nominatim, sin clave).
dependencies {
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(libs.play.services.location)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    testImplementation(libs.ktor.client.mock)
}
