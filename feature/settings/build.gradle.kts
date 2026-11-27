// The settings screen and the app-wide settings (theme). Each tool's own options page lives in that tool's module.
plugins {
    id("photo.kmp.compose")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.feature.settings"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:designsystem"))
            api(project(":core:data"))
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.resources {
    packageOfResClass = "org.rafee_m.photo.feature.settings.resources"
}
