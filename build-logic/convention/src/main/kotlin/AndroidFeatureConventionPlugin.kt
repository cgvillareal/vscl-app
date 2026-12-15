import ar.gob.santacruzdellago.buildlogic.libs
import ar.gob.santacruzdellago.buildlogic.library
import ar.gob.santacruzdellago.buildlogic.requireCoverage
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Capa `presentation` de un feature: Compose + ViewModel + Navigation type-safe + Koin.
 * Un feature nunca depende de otro feature: solo de `core:*` y de su propio `domain`.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("vscl.android.library.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
            requireCoverage()

            dependencies {
                add("implementation", project(":core:designsystem"))
                add("implementation", project(":core:common"))
                add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-navigation-compose"))
                add("implementation", libs.library("kotlinx-serialization-json"))
                add("implementation", platform(libs.library("koin-bom")))
                add("implementation", libs.library("koin-androidx-compose"))

                add("testImplementation", project(":core:testing"))
            }
        }
    }
}
