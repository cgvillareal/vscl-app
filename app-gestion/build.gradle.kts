plugins {
    alias(libs.plugins.vscl.android.application.compose)
}

android {
    namespace = "ar.gob.santacruzdellago.vscl.gestion"
    defaultConfig {
        applicationId = "ar.gob.santacruzdellago.vscl.gestion"
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
    implementation(projects.feature.claimsAdmin)
    implementation(projects.core.claims.data)
    implementation(projects.core.notifications)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    testImplementation(projects.core.testing)
}
