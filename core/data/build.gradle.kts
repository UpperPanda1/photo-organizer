// Saved state of the organizer (sessions and their items) in a Room database, and the app's settings file
// (DataStore).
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
            api(project(":core:batch"))
            api(project(":core:session"))
            api(project(":core:dedup"))
            api(libs.kotlinx.coroutines.core)
            api(libs.androidx.datastore.preferences.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
