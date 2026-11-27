// Showing photos and videos, shared by every tool: the image loader's thumbnail source (the system's thumbnails,
// then the file's EXIF thumbnail, then the file), what to load for a path, size and date formatting, zoom math.
plugins {
    id("photo.kmp.compose")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.core.media"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.coil.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
