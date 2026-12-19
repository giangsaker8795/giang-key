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
// No foojay toolchain resolver: CI/local provide JDK 21 directly, and resolving
// that plugin from the portal intermittently broke otherwise-green builds.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Funput"
include(":app")
include(":ime")
include(":keyboard-renderer")
include(":keyboard-ui")
include(":theme-runtime")
include(":theme-store")
include(":shortcut-store")
include(":ui-testing")
include(":funput-ui")
