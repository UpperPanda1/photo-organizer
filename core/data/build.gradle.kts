// Saved state of the organizer (sessions and their items) in a Room database.
// Room needs KSP; keeping it in this one module keeps code generation out of every other build.
plugins {
    id("photo.room")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.core.data"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:session"))
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
