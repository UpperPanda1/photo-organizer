// Batch tools: their list and the rename tool (options with a live preview, progress, result, undo).
plugins {
    id("photo.kmp.compose")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.feature.batch"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:data"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:media"))
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.compose.ui.backhandler)
            implementation(libs.coil.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.resources {
    packageOfResClass = "org.rafee_m.photo.feature.batch.resources"
}
