import ar.gob.santacruzdellago.buildlogic.configureKotlinAndroid
import ar.gob.santacruzdellago.buildlogic.configureQuality
import ar.gob.santacruzdellago.buildlogic.libs
import ar.gob.santacruzdellago.buildlogic.version
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import java.util.Properties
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
                val upload = uploadKey()
                if (upload != null) {
                    signingConfigs.create("upload") {
                        storeFile = file(upload.getValue("storeFile"))
                        storePassword = upload.getValue("storePassword")
                        keyAlias = upload.getValue("keyAlias")
                        keyPassword = upload.getValue("keyPassword")
                    }
                }
                buildTypes.getByName("release").apply {
                    // Clave de subida de Play (Play App Signing firma la versión final). Sin ella el
                    // release queda sin firmar: sirve para R8 y para los tests, no para publicar.
                    if (upload != null) signingConfig = signingConfigs.getByName("upload")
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

/**
 * Clave de subida: `release.storeFile`, `release.storePassword`, `release.keyAlias` y
 * `release.keyPassword` en local.properties, o las variables VSCL_RELEASE_* en CI. Nunca se versiona.
 */
private fun Project.uploadKey(): Map<String, String>? {
    val local = Properties().apply {
        rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
    }
    val keys = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    val values = keys.associateWith { key ->
        local.getProperty("release.$key")
            ?: providers.environmentVariable("VSCL_RELEASE_" + key.replace(Regex("([A-Z])"), "_$1").uppercase()).orNull
    }
    return if (values.values.all { !it.isNullOrBlank() }) values.mapValues { it.value.orEmpty() } else null
}
