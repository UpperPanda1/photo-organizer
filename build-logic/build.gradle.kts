plugins {
    `kotlin-dsl`
}

// The Gradle plugins our convention plugins apply must be on this build's classpath.
dependencies {
    implementation(libs.gradle.android)
    implementation(libs.gradle.kotlin)
    implementation(libs.gradle.compose)
    implementation(libs.gradle.compose.compiler)
    implementation(libs.gradle.detekt)
}
