---
name: add-module
description: Use when a new feature or shared library needs its own Gradle module under core/ or feature/ in this project.
---

# Add a module

Create a module only when it has real content now. Groups: `feature/<name>` for a screen or tool, `core/<name>` for code shared by several features.

## Steps

1. **Build file** `<group>/<name>/build.gradle.kts`:

   ```kotlin
   plugins {
       id("photo.kmp.compose") // has UI.  Use "photo.kmp.library" for a module without UI.
   }

   kotlin {
       android {
           namespace = "org.rafee_m.photo.<group>.<name>"
       }
       sourceSets {
           commonMain.dependencies {
               // implementation(project(":core:designsystem"))
               // implementation(libs.some.library)
           }
       }
   }

   // Only for modules with strings/images in src/commonMain/composeResources:
   compose.resources {
       packageOfResClass = "org.rafee_m.photo.<group>.<name>.resources"
   }
   ```

2. **Register** it in `settings.gradle.kts`: `include(":<group>:<name>")`.
3. **Sources** in `<group>/<name>/src/commonMain/kotlin/org/rafee_m/photo/<group>/<name>/`. Android-only code goes in `src/androidMain/kotlin/...` behind an `expect`/`actual` pair or an interface (see `core/designsystem` → `dynamicColorScheme`).
4. **Use** it: `implementation(project(":<group>:<name>"))` in `app/build.gradle.kts` (or another module's `commonMain.dependencies`). Features must not depend on other features.
5. **Tests**: UI and integration tests go in `app/src/test`. For pure-logic tests inside the module, enable host tests in its build file:

   ```kotlin
   kotlin {
       android {
           withHostTest {}
       }
       sourceSets {
           commonTest.dependencies { implementation(kotlin("test")) }
       }
   }
   ```

   and put them in `src/commonTest/kotlin/...`. `check` (and so `scripts/verify.sh`) runs them through the module's `allTests` task (confirmed with `:core:session`).
6. **Docs**: add the module to `SUMMARY.md` (§2 map, §4 modules) and `CHANGES.md` — skill `update-docs`.
7. `scripts/verify.sh`.

## Rules

- Namespace must be unique per module.
- Strings in `composeResources/values/strings.xml`, never hard-coded.
- Interactive elements tests need get a tag in a `<Feature>TestTags` object.
