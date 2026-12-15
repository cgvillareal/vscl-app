plugins {
    alias(libs.plugins.vscl.jvm.library)
    alias(libs.plugins.kotlin.serialization)
    application
}

// Corre en GitHub Actions (no en el teléfono): baja el sitio, normaliza y publica JSON en GitHub Pages.
// Uso: ./gradlew :tools:scraper:run --args="--out build/site --previous-meta meta.json"
application {
    mainClass = "ar.gob.santacruzdellago.vscl.scraper.MainKt"
}

dependencies {
    implementation(libs.jsoup)
    implementation(libs.kotlinx.serialization.json)

    // El plan pide JUnit Jupiter para el scraper (las apps usan JUnit 4).
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
