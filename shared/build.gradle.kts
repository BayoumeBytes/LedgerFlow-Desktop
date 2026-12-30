
plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

repositories {
    google()
    mavenCentral()
}

// Generates AppVersion.kt from app.version / app.versionCode in gradle.properties
val generateAppVersion by tasks.registering {
    val version = providers.gradleProperty("app.version")
    val code = providers.gradleProperty("app.versionCode")
    val outDir = layout.buildDirectory.dir("generated/appVersion")
    inputs.property("version", version)
    inputs.property("code", code)
    outputs.dir(outDir)
    doLast {
        val file = outDir.get().asFile.resolve("org/bayoumebytes/ledgerflow/AppVersion.kt")
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package org.bayoumebytes.ledgerflow
            |
            |object AppVersion {
            |    const val NAME = "${version.get()}"
            |    const val CODE = ${code.get()}
            |}
            |""".trimMargin()
        )
    }
}

kotlin {
    // Android
    android {
        namespace = "org.bayoumebytes.ledgerflow.shared"

        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }

        minSdk = 30

        androidResources.enable = true

        compilerOptions {
            jvmTarget.set(
                org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
            )
        }

        withHostTestBuilder {}.configure {}
    }

    // iOS
    iosArm64 {
        binaries.framework {
            baseName = "KotlinModules"
            isStatic = true
        }
    }

    iosSimulatorArm64 {
        binaries.framework {
            baseName = "KotlinModules"
            isStatic = true
        }
    }

    // Desktop JVM
    jvm {
        compilerOptions {
            jvmTarget.set(
                org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget("25")
            )
            freeCompilerArgs.add("-Xjdk-release=25")
        }
    }

    jvmToolchain(25)

    // Source sets
    sourceSets {
        commonMain {
            kotlin.srcDir("src")
            kotlin.srcDir(generateAppVersion)
            resources.srcDir("resources")

            dependencies {
                // Compose
                implementation("org.jetbrains.compose.hot-reload:hot-reload-runtime-api:1.3.0")
                implementation("org.jetbrains.compose.runtime:runtime")
                implementation("org.jetbrains.compose.foundation:foundation")
                implementation("org.jetbrains.compose.material3:material3:1.13.0")
                implementation("org.jetbrains.compose.ui:ui")
                implementation("org.jetbrains.compose.components:components-resources:1.13.0")
// Navigation and lifecycle
                implementation(libs.androidx.navigation.compose)
                implementation(libs.androidx.lifecycle.viewmodel.compose)
                implementation(libs.androidx.lifecycle.runtime.compose)

                // File handling
                implementation(libs.filekit.dialogs.compose)

                // Networking
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)

                // Image loading
                implementation("io.coil-kt.coil3:coil-compose:3.5.0")

                // Serialization
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")

                // Preferences
                implementation("com.russhwolf:multiplatform-settings:1.3.0")

                // PDF
                implementation(libs.pdfkmp)
                implementation(libs.pdfkmp.viewer)
            }
        }

        commonTest {
            kotlin.srcDir("test")
            resources.srcDir("testResources")

            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }

        // Android source set
        androidMain {
            kotlin.srcDir("src@android")

            dependencies {
                implementation(libs.ktor.client.okhttp)
                
            }
        }

       
        // JVM source set
        jvmMain {
            kotlin.srcDir("src@jvm")

            dependencies {
                implementation(libs.ktor.client.okhttp)

                // Nucleus: auto-update, OS trust store, notifications
                implementation(libs.nucleus.updater.runtime)
                implementation(libs.nucleus.native.http)
                implementation(libs.nucleus.native.http.okhttp)
                implementation(libs.nucleus.notification.common)

                // Desktop keyring integration
                implementation("com.github.javakeyring:java-keyring:1.0.4")
                implementation("de.swiesend:secret-service:3.0.0-alpha")

                
            }
        }

        jvmTest {
            kotlin.srcDir("test@jvm")

            dependencies {
                implementation(kotlin("test-junit5"))
            }
        }

        // Native source set hierarchy
val commonMain = getByName("commonMain")
val commonTest = getByName("commonTest")

val nativeMain = maybeCreate("nativeMain").apply {
    dependsOn(commonMain)
}

val nativeTest = maybeCreate("nativeTest").apply {
    dependsOn(commonTest)
}

val appleMain = maybeCreate("appleMain").apply {
    dependsOn(nativeMain)
}

val appleTest = maybeCreate("appleTest").apply {
    dependsOn(nativeTest)
}

// Explicitly create iOS intermediate source sets
val iosMain = maybeCreate("iosMain").apply {
    dependsOn(appleMain)
    kotlin.srcDir("src@ios")

    dependencies {
        implementation(libs.ktor.client.darwin)
    }
}

val iosTest = maybeCreate("iosTest").apply {
    dependsOn(appleTest)
    kotlin.srcDir("test@ios")
}

// Connect iOS targets to the shared iOS source sets
getByName("iosArm64Main").dependsOn(iosMain)
getByName("iosArm64Test").dependsOn(iosTest)

getByName("iosSimulatorArm64Main").dependsOn(iosMain)
getByName("iosSimulatorArm64Test").dependsOn(iosTest)
          
      }
}

// Existing Compose resource directory
compose.resources {
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = provider {
            layout.projectDirectory.dir("composeResources")
        }
    )

    packageOfResClass = "org.bayoumebytes.ledgerflow.resources"
    publicResClass = true
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

