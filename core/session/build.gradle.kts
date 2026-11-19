plugins {
    id("photo.kmp.library")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.core.session"
        withHostTest {}
    }
    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
