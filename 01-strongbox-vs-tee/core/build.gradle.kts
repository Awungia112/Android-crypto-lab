plugins {
    id("org.jetbrains.kotlin.jvm")
    application
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(kotlin("test"))
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// ./gradlew :core:run --args="/full/path/to/logcat.txt" prints a Markdown report.
application {
    mainClass.set("io.github.awungia112.cryptolab.core.ReportKt")
}

tasks.test {
    useJUnitPlatform()
}
