import androidx.room.gradle.RoomExtension
import com.android.build.api.dsl.LibraryExtension
import ar.gob.santacruzdellago.buildlogic.libs
import ar.gob.santacruzdellago.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Room con KSP. Los esquemas se exportan a `schemas/` y se versionan para probar migraciones. */
class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            pluginManager.apply("androidx.room")

            extensions.configure<RoomExtension> {
                schemaDirectory("$projectDir/schemas")
            }
            // MigrationTestHelper lee los esquemas exportados como assets de los tests (Robolectric).
            extensions.configure<LibraryExtension> {
                sourceSets.getByName("test").assets.directories.add("$projectDir/schemas")
            }

            dependencies {
                add("implementation", libs.library("androidx-room-runtime"))
                add("ksp", libs.library("androidx-room-compiler"))
                add("testImplementation", libs.library("androidx-room-testing"))
                add("testImplementation", libs.library("robolectric"))
                add("testImplementation", libs.library("androidx-test-ext-junit"))
            }
        }
    }
}
