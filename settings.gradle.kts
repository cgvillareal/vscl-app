pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "vscl-app"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// Apps
include(":app")
include(":app-gestion")

// Baseline Profiles y benchmark de arranque (corre en un emulador o teléfono)
include(":baselineprofile")

// Core
include(
    ":core:designsystem",
    ":core:network",
    ":core:database",
    ":core:datastore",
    ":core:location",
    ":core:claims:domain",
    ":core:claims:data",
    ":core:notifications",
    ":core:common",
    ":core:testing",
)

// Features del vecino: data · domain · presentation
listOf("home", "news", "services", "tourism", "digest", "map").forEach { feature ->
    include(":feature:$feature:data", ":feature:$feature:domain", ":feature:$feature:presentation")
}

// Reclamos: el dominio y los datos viven en core:claims (compartidos por las dos apps)
include(":feature:claims")
include(":feature:claims-admin")

// Herramientas
include(":tools:scraper")
