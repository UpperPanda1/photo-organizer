// The rules of the batch tools: what each file would be called and in which order to rename, and what a photo tells
// besides its picture. Pure Kotlin, no Android and no I/O: the caller brings the files and carries the plan out.
plugins {
    id("photo.kmp.library")
}

kotlin {
    android {
        namespace = "org.rafee_m.photo.core.batch"
        withHostTest {}
    }
    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
