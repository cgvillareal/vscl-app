plugins {
    alias(libs.plugins.vscl.android.feature)
}

// Reclamos del vecino: formulario de 3 pasos, duplicados cercanos y seguimiento.
dependencies {
    implementation(projects.core.claims.data)
    implementation(projects.core.location)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.osmdroid.android)
}
