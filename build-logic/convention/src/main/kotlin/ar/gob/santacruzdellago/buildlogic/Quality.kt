package ar.gob.santacruzdellago.buildlogic

import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/** ktlint + detekt + Kover en todos los módulos. */
internal fun Project.configureQuality() {
    pluginManager.apply("org.jlleitschuh.gradle.ktlint")
    pluginManager.apply("io.gitlab.arturbosch.detekt")
    pluginManager.apply("org.jetbrains.kotlinx.kover")

    extensions.configure<KtlintExtension> {
        version.set(libs.version("ktlint"))
        android.set(true)
        filter {
            exclude { it.file.path.contains("/build/") }
        }
    }

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        parallel = true
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        source.setFrom(
            "src/main/kotlin",
            "src/main/java",
            "src/test/kotlin",
            "src/test/java",
            "src/androidTest/kotlin",
            "src/androidTest/java",
        )
    }
    tasks.withType<Detekt>().configureEach {
        jvmTarget = libs.version("jvmTarget")
        reports {
            html.required.set(true)
            xml.required.set(true)
            sarif.required.set(true)
        }
    }
    // detekt 1.23.x está compilado contra Kotlin 2.0.21: no dejar que el KGP del proyecto lo alinee.
    configurations.matching { it.name == "detekt" }.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlin") useVersion(DETEKT_KOTLIN_VERSION)
        }
    }
}

/** Regla de CLAUDE.md: Kover ≥ 80 % en domain y presentation. */
internal fun Project.requireCoverage(minPercent: Int = MIN_COVERAGE) {
    extensions.configure<KoverProjectExtension> {
        reports {
            // La regla mide ViewModels, mappers y dominio. Los composables se prueban con Compose UI Test
            // y quedan fuera del porcentaje, igual que el cableado de Koin y la navegación.
            filters {
                excludes {
                    annotatedBy(
                        "androidx.compose.runtime.Composable",
                        "androidx.compose.ui.tooling.preview.Preview",
                    )
                    classes("*ComposableSingletons*", "*.BuildConfig", "*.R", "*.R\$*")
                    packages("*.di", "*.navigation")
                }
            }
            verify {
                rule {
                    minBound(minPercent)
                }
            }
        }
    }
}

private const val DETEKT_KOTLIN_VERSION = "2.0.21"
private const val MIN_COVERAGE = 80
