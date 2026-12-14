import ar.gob.santacruzdellago.buildlogic.configureCompose
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("vscl.android.library")
            configureCompose(extensions.getByType<LibraryExtension>())
        }
    }
}
