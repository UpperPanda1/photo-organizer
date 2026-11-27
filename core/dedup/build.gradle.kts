// Finding duplicate photos and videos: exact copies, similar photos, photos of the same scene. Pure Kotlin, no
// Android and no I/O: files are read through interfaces that `:core:data` implements (with its cache).
plugins {
    id("photo.kmp.library")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.core.dedup"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
