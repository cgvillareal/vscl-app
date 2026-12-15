plugins {
    alias(libs.plugins.vscl.android.feature)
}

dependencies {
    implementation(projects.feature.map.domain)
    implementation(libs.osmdroid.android)
}
