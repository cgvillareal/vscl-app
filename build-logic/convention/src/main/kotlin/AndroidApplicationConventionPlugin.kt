import ar.gob.santacruzdellago.buildlogic.configureKotlinAndroid
import ar.gob.santacruzdellago.buildlogic.configureQuality
import ar.gob.santacruzdellago.buildlogic.libs
import ar.gob.santacruzdellago.buildlogic.version
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            configureQuality()

            extensions.configure<ApplicationExtension> {
                configureKotlinAndroid(this)
                defaultConfig.targetSdk = libs.version("targetSdk").toInt()
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                buildTypes.getByName("release").apply {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro",
                    )
                }
                buildTypes.getByName("debug").applicationIdSuffix = ".debug"
                lint.checkDependencies = true
            }
        }
    }
}
