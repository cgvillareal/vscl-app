// Los plugins se declaran acá (apply false) para que build-logic y los módulos compartan un solo classpath.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.kover)
}

// Reporte de cobertura agregado: ./gradlew koverHtmlReport
dependencies {
    subprojects
        .filter { it.buildFile.exists() }
        .filter { it.path != ":baselineprofile" } // corre en un dispositivo, sin tests unitarios
        .forEach { kover(project(it.path)) }
}
