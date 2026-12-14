import ar.gob.santacruzdellago.buildlogic.bundle
import ar.gob.santacruzdellago.buildlogic.configureKotlinAndroid
import ar.gob.santacruzdellago.buildlogic.configureQuality
import ar.gob.santacruzdellago.buildlogic.libs
import ar.gob.santacruzdellago.buildlogic.vsclNamespace
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            configureQuality()

            extensions.configure<LibraryExtension> {
                configureKotlinAndroid(this)
                namespace = vsclNamespace()
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }

            dependencies {
                add("testImplementation", libs.bundle("unit-test"))
            }
        }
    }
}
