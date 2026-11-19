// A shared (non-UI) module that holds a Room database: everything photo.kmp.library gives, plus KSP with
// the Room compiler for the Android target, the Room runtime, and the schema export folder.
plugins {
    id("photo.kmp.library")
    id("com.google.devtools.ksp")
    id("androidx.room3")
}

kotlin {
    compilerOptions {
        // Room's database constructor is an expect object whose actual is generated (Beta in Kotlin).
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    sourceSets {
        commonMain.dependencies {
            implementation(catalog.library("androidx-room3-runtime"))
        }
    }
}

dependencies {
    // One line per target; add e.g. "kspIosArm64" when another platform is added.
    add("kspAndroid", catalog.library("androidx-room3-compiler"))
}

room3 {
    // Exported schema per database version; committed so later versions can be migrated and checked.
    schemaDirectory("$projectDir/schemas")
}
