import com.android.build.api.variant.BuildConfigField
import java.util.Properties

plugins {
    alias(libs.plugins.vscl.android.application.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.baselineprofile)
}

// Proyecto de Supabase: URL y clave pública (anon/publishable) en local.properties, que no se versiona.
// Sin ellas la app compila igual y los reclamos esperan en la cola local.
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

fun localProperty(name: String): String = localProperties.getProperty(name).orEmpty().replace("\"", "")

android {
    namespace = "ar.gob.santacruzdellago.vscl"
    defaultConfig {
        applicationId = "ar.gob.santacruzdellago.vscl"
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "SUPABASE_URL", "\"${localProperty("supabase.url")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${localProperty("supabase.anonKey")}\"")
        // Firebase (avisos push): datos públicos de google-services.json, también en local.properties.
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${localProperty("firebase.projectId")}\"")
        buildConfigField("String", "FIREBASE_SENDER_ID", "\"${localProperty("firebase.senderId")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${localProperty("firebase.apiKey")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${localProperty("firebase.appId.vecino")}\"")
        // Vacío: los datos salen de GitHub Pages. Solo los builds de benchmark aceptan otra URL.
        buildConfigField("String", "DATA_BASE_URL", "\"\"")
        // Tests de UI en dispositivo: reemplaza internet y el GPS (ver VsclTestRunner).
        testInstrumentationRunner = "ar.gob.santacruzdellago.vscl.VsclTestRunner"
    }
    buildFeatures {
        buildConfig = true
    }
}

// Builds de benchmark (Baseline Profiles): pueden leer el JSON de un servidor local para que el perfil
// cubra listas con datos, p. ej. -Pvscl.dataBaseUrl=http://localhost:8080/ con `adb reverse`.
// El build publicado no cambia: sin la propiedad y sin tráfico en claro.
val benchmarkDataBaseUrl = providers.gradleProperty("vscl.dataBaseUrl").orElse("")
androidComponents {
    onVariants { variant ->
        if (variant.buildType !in setOf("nonMinifiedRelease", "benchmarkRelease")) return@onVariants
        variant.buildConfigFields?.put(
            "DATA_BASE_URL",
            benchmarkDataBaseUrl.map { BuildConfigField("String", "\"$it\"", "JSON de un servidor local") },
        )
        variant.sources.manifests.addStaticManifestFile("src/benchmark/AndroidManifest.xml")
        variant.sources.res?.addStaticSourceDirectory("src/benchmark/res")
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.location)
    implementation(projects.core.notifications)
    implementation(projects.feature.home.presentation)
    implementation(projects.feature.home.data)
    implementation(projects.feature.news.presentation)
    implementation(projects.feature.news.data)
    implementation(projects.feature.services.presentation)
    implementation(projects.feature.services.data)
    implementation(projects.feature.tourism.presentation)
    implementation(projects.feature.tourism.data)
    implementation(projects.feature.digest.presentation)
    implementation(projects.feature.digest.data)
    implementation(projects.feature.map.presentation)
    implementation(projects.feature.map.data)
    implementation(projects.feature.claims)
    implementation(projects.core.claims.data)
    implementation(projects.core.notifications)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(projects.baselineprofile)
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
    androidTestImplementation(libs.androidx.work.runtime.ktx)
    androidTestImplementation(libs.androidx.room.runtime)

    testImplementation(projects.core.testing)
    testImplementation(libs.koin.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.ktor.client.mock)
}
