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

rootProject.name = "android-crypto-lab"

// core: plain Kotlin, runs and is tested on the laptop.
// app:  the Android app that runs the experiments on a phone.
include(":core", ":app")
