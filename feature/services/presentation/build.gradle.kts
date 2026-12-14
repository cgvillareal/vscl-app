plugins {
    alias(libs.plugins.vscl.android.feature)
}

dependencies {
    implementation(projects.feature.services.domain)
}
