plugins {
    alias(libs.plugins.vscl.android.library)
}

dependencies {
    api(projects.feature.map.domain)
    implementation(projects.core.database)
    implementation(libs.kotlinx.coroutines.core)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)

    testImplementation(projects.core.testing)
}
