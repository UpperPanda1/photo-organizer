pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "photo-organizer"

include(":app")
include(":core:batch")
include(":core:data")
include(":core:dedup")
include(":core:designsystem")
include(":core:media")
include(":core:session")
include(":feature:batch")
include(":feature:dedup")
include(":feature:home")
include(":feature:organizer")
include(":feature:settings")
