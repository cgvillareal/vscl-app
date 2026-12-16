plugins {
    alias(libs.plugins.vscl.android.library)
    alias(libs.plugins.vscl.android.room)
}

dependencies {
    implementation(projects.core.common)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
}
