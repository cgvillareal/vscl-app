plugins {
    alias(libs.plugins.vscl.android.library.compose)
}

dependencies {
    api(projects.core.common)
    api(libs.coil.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
    implementation(libs.coil.network.ktor3)
    implementation(libs.ktor.client.okhttp)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.material.icons.core)
}
