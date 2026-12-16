plugins {
    alias(libs.plugins.vscl.android.library)
}

// Fakes, MainDispatcherRule y builders para los tests de todos los módulos.
dependencies {
    api(projects.core.common)
    api(projects.core.database)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
    api(libs.mockk)
    // Chequeos de accesibilidad para los tests de Compose.
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui.test.junit4)
    // Backend simulado para los tests de UI en dispositivo (Supabase y GitHub Pages).
    api(libs.ktor.client.mock)
    api(libs.androidx.test.runner)
    implementation(libs.kotlinx.serialization.json)
}
