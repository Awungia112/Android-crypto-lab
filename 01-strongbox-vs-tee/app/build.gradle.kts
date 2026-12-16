plugins {
    // Android Gradle Plugin 9 compiles Kotlin by itself: no separate Kotlin plugin.
    id("com.android.application")
}

android {
    namespace = "io.github.awungia112.cryptolab"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.awungia112.cryptolab"
        minSdk = 28 // Android 9, the first version with StrongBox
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
}
