pluginManagement {
    repositories {
        google()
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

rootProject.name = "FireEscape"

include(":core-model")
include(":launcher")

// M0.2 spike: plugin transport across APKs. See docs/adr/0004-plugin-form-and-transport.md.
include(":plugin-api")
include(":spike-plugin")

// M0.8: contract checks and a mock host that runs plugins without the launcher.
include(":conformance-kit")

// M1.2: reference launch-source plugin.
include(":reference-launch-source")

// M1.4: reference wallpaper plugin.
include(":reference-wallpaper")

// M2.3: reference content-rows plugin.
include(":reference-content-rows")

// M2.4: reference catalog plugin.
include(":reference-catalog")

// M2.5: reference availability plugin.
include(":reference-availability")

// M2.6: reference local recommendation plugin.
include(":reference-recommendation")

// M2.7: reference widgets plugin.
include(":reference-widgets")

// M2.8: reference idle plugin.
include(":reference-idle")
