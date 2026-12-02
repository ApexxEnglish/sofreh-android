pluginManagement {
    repositories {
        google()
        // Google's copy of Maven Central: avoids Maven Central's "429 Too Many Requests" on GitHub runners
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Google's copy of Maven Central: avoids Maven Central's "429 Too Many Requests" on GitHub runners
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // Poolakey (Cafe Bazaar in-app billing) is published through JitPack
        maven("https://jitpack.io")
    }
}

rootProject.name = "sofrechi"
include(":app")
