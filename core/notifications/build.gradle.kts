plugins {
    alias(libs.plugins.vscl.android.library)
}

// FCM sin el plugin google-services: las apps pasan los datos públicos de Firebase desde
// local.properties y, si faltan, compilan igual y no registran avisos.
dependencies {
    implementation(projects.core.common)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.androidx.core.ktx)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
}
