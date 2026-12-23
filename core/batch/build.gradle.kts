// The rules of the batch tools (renaming so far): what each file would be called and in which order to rename. Pure
// Kotlin, no Android and no I/O: the caller brings the files and the folders' contents, and carries the plan out.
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
