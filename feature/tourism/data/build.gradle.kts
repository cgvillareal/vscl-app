plugins {
    alias(libs.plugins.vscl.android.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(projects.feature.tourism.domain)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
}
