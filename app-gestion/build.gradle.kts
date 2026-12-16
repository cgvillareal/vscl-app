import java.util.Properties

plugins {
    alias(libs.plugins.vscl.android.application.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Mismo proyecto de Supabase que la app del vecino: URL y clave pública en local.properties (no se versiona).
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

fun localProperty(name: String): String = localProperties.getProperty(name).orEmpty().replace("\"", "")

android {
    namespace = "ar.gob.santacruzdellago.vscl.gestion"
    defaultConfig {
        applicationId = "ar.gob.santacruzdellago.vscl.gestion"
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "SUPABASE_URL", "\"${localProperty("supabase.url")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${localProperty("supabase.anonKey")}\"")
        // Firebase (avisos push): datos públicos de google-services.json, también en local.properties.
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${localProperty("firebase.projectId")}\"")
        buildConfigField("String", "FIREBASE_SENDER_ID", "\"${localProperty("firebase.senderId")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${localProperty("firebase.apiKey")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${localProperty("firebase.appId.gestion")}\"")
        // Tests de UI en dispositivo: reemplaza internet (ver GestionTestRunner).
        testInstrumentationRunner = "ar.gob.santacruzdellago.vscl.gestion.GestionTestRunner"
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.datastore)
    implementation(projects.feature.claimsAdmin)
    implementation(projects.core.claims.data)
    implementation(projects.core.notifications)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    androidTestImplementation(projects.core.testing)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.koin.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.ktor.client.mock)
}
