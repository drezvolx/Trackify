pluginManagement {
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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Trackify"
include(":app")
include(":core:domain")
include(":core:data")
include(":core:performance")
include(":core:designsystem")
include(":core:model")
include(":core:database")
include(":feature:home")
include(":feature:rekap")
include(":feature:locations")
include(":feature:notes")
include(":feature:settings")
include(":baselineprofile")
