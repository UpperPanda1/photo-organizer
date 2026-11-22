plugins {
    id("photo.kmp.compose")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.feature.home"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:designsystem"))
        }
    }
}

compose.resources {
    packageOfResClass = "org.rafee_m.photo.feature.home.resources"
}
