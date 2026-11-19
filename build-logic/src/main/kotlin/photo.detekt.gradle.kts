// Static analysis + formatting for every module. Rules: config/detekt/detekt.yml
plugins {
    id("io.gitlab.arturbosch.detekt")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    // KMP modules keep sources in src/<sourceSet>/kotlin, Android modules in src/<sourceSet>/java|kotlin.
    source.setFrom(fileTree("src") { include("**/*.kt") })
}

dependencies {
    "detektPlugins"(catalog.library("detekt-formatting"))
}

tasks.named("check") { dependsOn("detekt") }
