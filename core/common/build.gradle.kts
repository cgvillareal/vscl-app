plugins {
    alias(libs.plugins.vscl.android.library)
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    api(libs.androidx.annotation)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
}
