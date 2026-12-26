---
name: setup-android-sdk
description: Use at the start of a cloud session, or when a Gradle build fails with "SDK location not found", missing Android platform, or dependency downloads failing with 404/429 from repo.maven.apache.org.
---

# Set up a fresh container to build the app

## 1. Android SDK

```bash
scripts/setup-android-sdk.sh
```

Installs the command-line tools into `~/android-sdk`, accepts licences and writes `local.properties`. It installs the SDK platform and build-tools too (newer command-line tools leave Gradle unable to).

## 2. Check Maven Central

```bash
for i in 1 2 3 4 5 6 7 8; do curl -s -o /dev/null -w '%{http_code} ' https://repo.maven.apache.org/maven2/junit/junit/4.13.2/junit-4.13.2.pom; done
```

All `200`: skip step 3. Any `404` or `429`: Maven Central is rate-limiting this network and Gradle will fail and cache the failures.

## 3. Mirror (only if step 2 failed, and only with the owner's approval)

The owner approved this once (2026-11-14) for **container-local** use. Ask again in a new session before applying it; it changes where build dependencies come from. Never put the mirror into any file inside the repository.

`~/.gradle/init.d/maven-central-mirror.init.gradle.kts`:

```kotlin
val central = "https://repo.maven.apache.org/maven2"
val mirror = "https://maven-central.storage-download.googleapis.com/maven2/"

fun RepositoryHandler.useMirror() = all {
    if (this is MavenArtifactRepository && url.toString().startsWith(central)) setUrl(mirror)
}

beforeSettings {
    pluginManagement.repositories.useMirror()
    dependencyResolutionManagement.repositories.useMirror()
}
allprojects {
    buildscript.repositories.useMirror()
    repositories.useMirror()
}
```

Robolectric downloads Android runtime jars by itself at test time; point it at the same mirror in `~/.gradle/gradle.properties`:

```properties
robolectric.dependency.repo.url=https://maven-central.storage-download.googleapis.com/maven2
```

If Gradle already cached failed downloads ("Could not find ..." in under a second), clear them:

```bash
rm -rf ~/.gradle/caches/modules-2/metadata-*
```

## 4. Confirm

```bash
./gradlew :app:assembleDebug
```

The first build takes several minutes (downloads). Then use the `verify-build` skill.
