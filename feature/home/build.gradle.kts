plugins {
    id("photo.kmp.compose")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.feature.home"
    }
}

compose.resources {
    packageOfResClass = "org.rafee_m.photo.feature.home.resources"
}
