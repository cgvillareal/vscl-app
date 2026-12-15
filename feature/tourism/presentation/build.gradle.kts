plugins {
    alias(libs.plugins.vscl.android.feature)
}

dependencies {
    implementation(projects.feature.tourism.domain)
    implementation(libs.androidx.compose.material.icons.core)
}
