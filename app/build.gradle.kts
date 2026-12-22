// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// ---- Release signing -------------------------------------------------------
// Credentials come from keystore.properties in the project root. That file is
// git-ignored, and the keystore it points to (*.jks) is git-ignored too and
// kept outside the project - see "Release signing" in README.md.
//
// The file is intentionally optional, so debug builds and release builds on a
// clean clone still work; the release APK is then simply left unsigned.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val releaseSigningConfigured = keystorePropertiesFile.isFile

fun loadKeystoreProperties(file: File): Properties =
    Properties().apply { file.inputStream().use { load(it) } }

fun Properties.requiredProperty(key: String): String =
    getProperty(key) ?: error("Missing $key in keystore.properties")

android {
    namespace = "io.github.abukaram01.smartqibla"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.abukaram01.smartqibla"
        // Android 10. Per-app language selection, the location APIs and the
        // edge-to-edge window handling used by the app all build on this floor.
        minSdk = 29
        targetSdk = 37
        versionCode = 2
        versionName = "0.1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // AGP adds an encrypted "dependency metadata" block to every APK and bundle that
    // only Google can read. Nothing in this app needs it, and F-Droid rejects APKs
    // that contain it, so leave it out.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            val credentials = loadKeystoreProperties(keystorePropertiesFile)
            create("release") {
                storeFile = rootProject.file(credentials.requiredProperty("storeFile"))
                storePassword = credentials.requiredProperty("storePassword")
                keyAlias = credentials.requiredProperty("keyAlias")
                keyPassword = credentials.requiredProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }

            // R8: removes unused code and resources and shortens names. Nearly all of what
            // it removes comes from the libraries (Material, AppCompat, ...). If a release
            // build ever misbehaves, add a keep rule to src/main/keepRules/rules.keep.
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // registerForActivityResult() and enableEdgeToEdge().
    implementation(libs.androidx.activity.ktx)
    // AppCompatDelegate: per-app language selection, backported before Android 13.
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    // LocationListenerCompat, window-insets helpers and Kotlin extensions.
    implementation(libs.androidx.core.ktx)
    // Material 3 theme, buttons and bottom sheets.
    implementation(libs.material)

    // JVM unit tests (angle math, Qibla math, heading estimation, language list).
    testImplementation(libs.junit)
    // On-device instrumented tests.
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
