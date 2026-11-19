// Base for every shared (Kotlin Multiplatform) module. Android is the only target for now;
// add more targets here when the app goes to other platforms.
// Android Lint for these modules runs from :app (lint.checkDependencies = true).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("photo.detekt")
}

kotlin {
    android {
        compileSdk = catalog.version("android-compileSdk").toInt()
        minSdk = catalog.version("android-minSdk").toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(catalog.version("jvmTarget")))
        }
    }
}
