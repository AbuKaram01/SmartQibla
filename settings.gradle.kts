// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

// Where Gradle looks for build plugins. The content filters keep Android and
// Google plugins resolving from Google's repository only.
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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
// Library repositories are declared here, once, for the whole build; individual
// modules are not allowed to add their own (FAIL_ON_PROJECT_REPOS).
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SmartQibla"
include(":app")
