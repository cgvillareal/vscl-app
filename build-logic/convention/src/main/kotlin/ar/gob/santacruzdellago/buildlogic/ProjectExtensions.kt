package ar.gob.santacruzdellago.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.version(alias: String): String = findVersion(alias).get().requiredVersion

internal fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

internal fun VersionCatalog.bundle(alias: String) = findBundle(alias).get()

/** `:feature:home:data` → `ar.gob.santacruzdellago.vscl.feature.home.data` */
internal fun Project.vsclNamespace(): String =
    "ar.gob.santacruzdellago.vscl" +
        path.replace('-', '.').replace(':', '.')
