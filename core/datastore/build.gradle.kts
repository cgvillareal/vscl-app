plugins {
    alias(libs.plugins.vscl.android.library)
}

dependencies {
    api(libs.androidx.datastore.preferences)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
}
