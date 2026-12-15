plugins {
    alias(libs.plugins.vscl.android.feature)
}

// VSCL Gestión: login del personal, bandeja, detalle con acciones, mapa y tablero.
dependencies {
    implementation(projects.core.claims.data)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.osmdroid.android)
}
