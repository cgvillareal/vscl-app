plugins {
    alias(libs.plugins.vscl.android.library)
    alias(libs.plugins.kotlin.serialization)
}

// Dominio y datos de reclamos, compartidos por la app del vecino y por Gestión.
dependencies {
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
}
