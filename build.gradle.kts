
plugins {
    base

    // Android Gradle Plugin
    id("com.android.application") version "9.3.1" apply false
    id("com.android.kotlin.multiplatform.library") version "9.3.1" apply false

    // Kotlin
    kotlin("jvm") version "2.4.21" apply false
    kotlin("multiplatform") version "2.4.21" apply false
    kotlin("plugin.serialization") version "2.4.21" apply false

    // Compose Multiplatform and Compose compiler
    id("org.jetbrains.compose") version "1.13.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false

    // Desktop packaging and window shell
    id("dev.nucleusframework") version "3.0.9" apply false
}
