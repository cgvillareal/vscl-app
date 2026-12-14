import ar.gob.santacruzdellago.buildlogic.bundle
import ar.gob.santacruzdellago.buildlogic.configureKotlinJvm
import ar.gob.santacruzdellago.buildlogic.configureQuality
import ar.gob.santacruzdellago.buildlogic.libs
import ar.gob.santacruzdellago.buildlogic.library
import ar.gob.santacruzdellago.buildlogic.requireCoverage
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Kotlin puro: capas `domain` y `tools:scraper`. Sin Android ni Compose. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            pluginManager.apply("com.android.lint")
            configureQuality()
            configureKotlinJvm()
            if (name == "domain") requireCoverage()

            dependencies {
                add("implementation", libs.library("kotlinx-coroutines-core"))
                add("testImplementation", libs.bundle("unit-test"))
            }
        }
    }
}
