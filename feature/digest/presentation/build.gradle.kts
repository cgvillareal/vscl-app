plugins {
    alias(libs.plugins.vscl.android.feature)
}

dependencies {
    implementation(projects.feature.digest.domain)
    implementation(libs.androidx.compose.material.icons.core)
}
