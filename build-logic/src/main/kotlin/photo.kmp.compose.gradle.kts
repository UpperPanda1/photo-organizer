// Shared module that contains Compose UI.
plugins {
    id("photo.kmp.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        // Needed so Compose Multiplatform resources (strings, images) are packaged on Android.
        androidResources { enable = true }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(catalog.library("compose-runtime"))
            implementation(catalog.library("compose-foundation"))
            implementation(catalog.library("compose-ui"))
            implementation(catalog.library("compose-material3"))
            implementation(catalog.library("compose-material-icons-extended"))
            implementation(catalog.library("compose-resources"))
        }
    }
}
