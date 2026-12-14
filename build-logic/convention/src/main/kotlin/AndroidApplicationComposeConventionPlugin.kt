import ar.gob.santacruzdellago.buildlogic.configureCompose
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class AndroidApplicationComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("vscl.android.application")
            configureCompose(extensions.getByType<ApplicationExtension>())
        }
    }
}
