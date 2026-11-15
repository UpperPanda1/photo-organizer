plugins {
    id("photo.kmp.compose")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.feature.organizer"
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:data"))
            implementation(project(":core:designsystem"))
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.compose.ui.backhandler)
        }
    }
}

compose.resources {
    packageOfResClass = "org.rafee_m.photo.feature.organizer.resources"
}
