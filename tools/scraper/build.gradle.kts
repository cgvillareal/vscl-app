plugins {
    alias(libs.plugins.vscl.jvm.library)
}

// Corre en GitHub Actions (no en el teléfono): baja el sitio, normaliza y publica JSON en GitHub Pages.
dependencies {
    implementation(libs.jsoup)
}
