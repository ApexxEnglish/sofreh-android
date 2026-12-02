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
        // Poolakey (Cafe Bazaar in-app billing) is published through JitPack
        maven("https://jitpack.io")
    }
}

rootProject.name = "sofrechi"
include(":app")
