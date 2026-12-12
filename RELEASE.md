# Releasing Photo Organizer (GitHub + F-Droid)

1. [Before the first release: to-do list](#1-before-the-first-release-to-do-list)
2. [Store files](#2-store-files)
3. [One-time set-up: the signing key](#3-one-time-set-up-the-signing-key)
4. [Publishing a release on GitHub](#4-publishing-a-release-on-github)
5. [Submitting to F-Droid](#5-submitting-to-f-droid)
6. [If F-Droid's build does not match ours](#6-if-f-droids-build-does-not-match-ours)
7. [Sources](#7-sources)

Checked on 2026-12-12 against the F-Droid documentation listed in [section 7](#7-sources). The structure follows the owner's LLM Central release set-up.

## 1. Before the first release: to-do list

| # | What | Why | Who |
|---|---|---|---|
| 1 | **Final application id.** `org.rafee_m.photo` is provisional (`gradle/libs.versions.toml` → `app-applicationId`) | It can never change after the first F-Droid release: Android treats another id as another app | Owner decides |
| 2 | **Make the repository public** (it is private now) | F-Droid builds only from public source | Owner |
| 3 | **Three months of public development.** F-Droid's Inclusion Policy asks for it, with exceptions; the repository was created on 2026-11-14 and is not public yet | A reviewer may ask the merge request to wait | Owner (mention it in the merge request, or wait) |
| 4 | **Screenshots** in `fastlane/metadata/android/en-US/images/phoneScreenshots/`, named `1.png`, `2.png`, … (2 to 6 is usual; PNG or JPEG) | F-Droid shows them; they also fill the README's screenshot row (un-comment the block there, one line per picture) | Owner (phone) |
| 5 | **How releases are signed** (section 3): your own key, with F-Droid publishing your APK after checking that its build matches (set up here, as in LLM Central), or F-Droid's key (no secrets; then GitHub and F-Droid APKs cannot update each other) | Can't be changed later without users reinstalling | Owner decides |
| 6 | **Signing key + four GitHub secrets** (section 3), then one dry run with the real key to read the fingerprint | The Release workflow needs them; F-Droid needs the fingerprint | Owner (once) |
| 7 | ✅ Store texts, first changelog, 512×512 store icon (`scripts/store-icon.py`) | F-Droid's listing | Done 2026-12-12 |
| 8 | ✅ Release workflow with F-Droid's signature check and a two-build reproducibility check (`.github/workflows/release.yml`) | Section 4 | Done 2026-12-12 |
| 9 | ✅ Version 1.0.0, version code 1 | Section 4 | Done 2026-12-12 |

## 2. Store files

Paths checked against F-Droid's "All About Descriptions, Graphics, and Screenshots":

```
fastlane/metadata/android/en-US/
├── title.txt               app name, at most 50 characters           ("Photo Organizer")
├── short_description.txt   one line, at most 80 characters (mandatory)
├── full_description.txt    at most 4000 characters, simple HTML (b, i, ul, li, …) allowed
├── changelogs/
│   └── 1.txt               "What's new" for versionCode 1, at most 500 characters (next release: 2.txt)
└── images/
    ├── icon.png            512×512 store icon, made by scripts/store-icon.py
    ├── featureGraphic.png  optional landscape banner (usually 1024×500)
    └── phoneScreenshots/
        ├── 1.png           to do (to-do 4)
        └── 2.png …
```

The changelog's file name is the version code exactly (`1.txt`, not `001.txt`). Another language goes in a sibling folder with the same layout (`fastlane/metadata/android/de-DE/`). After changing the launcher icon, run `python3 scripts/store-icon.py fastlane/metadata/android/en-US/images/icon.png` (its shapes are copied from the launcher icon; change them there too).

## 3. One-time set-up: the signing key

Android installs an **update** only if it is signed with the **same key** as the installed app. If the key is lost, the app can never be updated again; users would have to uninstall it and lose their sessions. Keep a copy in a password manager and one offline.

1. **Create the key** on your computer (`keytool` comes with any JDK). Keep the file outside the repository; `.gitignore` already excludes `*.jks` and `*.keystore`.
   ```bash
   keytool -genkeypair -v -keystore photo-organizer-release.jks -alias photo-organizer \
     -keyalg RSA -keysize 4096 -validity 10000
   ```
2. **Add four secrets** on GitHub: Settings → Secrets and variables → Actions → New repository secret.

   | Secret | Value |
   |---|---|
   | `RELEASE_KEYSTORE_BASE64` | the output of `base64 -w0 photo-organizer-release.jks` (macOS: `base64 -i photo-organizer-release.jks`) |
   | `RELEASE_KEYSTORE_PASSWORD` | the keystore password |
   | `RELEASE_KEY_ALIAS` | `photo-organizer` |
   | `RELEASE_KEY_PASSWORD` | the same password: current `keytool` makes a PKCS12 keystore, which has one password for store and key |

3. **Read the fingerprint**: Actions → Release → Run workflow → key `real`. The run's summary page shows `Signer #1 certificate SHA-256 digest: …`; that is F-Droid's `AllowedAPKSigningKeys` (lower case, no colons). `keytool -list -v -keystore photo-organizer-release.jks` shows the same value with colons.

If you choose F-Droid's key instead (to-do 5), skip this section, delete `Binaries` and `AllowedAPKSigningKeys` from the recipe in section 5, and use the Release workflow only for dry runs, or not at all.

## 4. Publishing a release on GitHub

`.github/workflows/release.yml` builds and signs the release when a tag `v<versionName>` is pushed.

**Dry run (publishes nothing):** Actions → **Release** → Run workflow, key `test` (a throw-away key made in the run) or `real` (your secrets). A pull request into `main` that changes the workflow, `app/build.gradle.kts`, `gradle/libs.versions.toml` or `app/proguard-rules.pro` runs the same dry run with a test key. The **Run workflow** button appears once the workflow is on `main`.

**What every run does:**
1. Checks that `fastlane/…/changelogs/<versionCode>.txt` exists and has at most 500 characters, and, for a tag, that the tag is `v` + `app-versionName`.
2. Builds the unsigned release APK (`:app:assembleRelease`, Gradle's build cache off, JDK 21 as in CI). The tagged commit has already passed `ci.yml`'s full gate on its branch.
3. Builds it a second time from a fresh clone in another folder and requires identical bytes (else it lists the entries that differ).
4. Signs it with `apksigner` from build-tools 34.0.0 (never 35 or later, which F-Droid's check cannot verify).
5. Runs F-Droid's own check (`apksigcopier compare`), and shows the APK's SHA-256 and the key's fingerprint on the summary page.
6. For a tag: creates the release "Photo Organizer 1.0.0" with `PhotoOrganizer-1.0.0.apk` (notes = the changelog and the APK's SHA-256), or adds the APK to a release you created on GitHub's page.

**Every release:**
1. In `gradle/libs.versions.toml`, raise `app-versionCode` by 1 and set `app-versionName`.
2. Write `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (at most 500 characters).
3. Update `CHANGES.md`, and `README.md` if features changed; redraw its badges with `python3 scripts/readme-badges.py` (version, APK size). Merge into `main`; wait for CI to be green.
4. Tag the merged commit on `main`: GitHub → Releases → Draft a new release → tag `v1.0.0` (exactly `v` + versionName) → target `main` → Publish. Or from a terminal: `git tag v1.0.0 && git push origin v1.0.0`.
5. Watch Actions → Release, then install the APK to check it. Its id is `org.rafee_m.photo` (or the final one), so it sits next to the debug (`.debug`) and benchmark (`.benchmark`) builds.

**If a tag was wrong:** delete the release and the tag on GitHub (and locally: `git tag -d v1.0.0`), fix, tag again. Never reuse a version code that users may have installed.

## 5. Submitting to F-Droid

F-Droid builds the app itself from the tagged source, using a recipe in its **fdroiddata** repository on GitLab. The merge request, the GitLab account and the answers to reviewers are the owner's.

**Eligibility (Inclusion Policy, read 2026-12-12):**

| Requirement | Status |
|---|---|
| Free licence, licence file | ✅ GPL-3.0 (`LICENSE`) |
| Public source, buildable with free tools | ⚠️ builds with Gradle and the Android SDK from the command line (`scripts/verify.sh`); the repository is still private (to-do 2) |
| Only free dependencies, from trusted Maven repositories | ✅ `settings.gradle.kts` allows only Google's Maven, Maven Central and (plugins only) the Gradle Plugin Portal; the libraries are AndroidX, JetBrains Compose / Kotlin, Coil and Media3 (Apache-2.0) |
| No Google Play Services, Firebase, analytics, ads, trackers | ✅ none; `dependenciesInfo` is off, so the APK carries no Google-readable dependency block |
| No binaries in the source | ✅ only `gradle/wrapper/gradle-wrapper.jar`, which F-Droid's scanner handles itself |
| No downloading of executable code, no network | ✅ no `INTERNET` permission (`PermissionsTest`) |
| Artwork licensed | ✅ the icon is the project's own vector drawing |
| Unique application id | ⚠️ provisional (to-do 1) |
| At least 3 months of public development | ⚠️ to-do 3 |
| Store texts and icon in the repository | ✅; screenshots to do (to-do 4) |
| Tag per release | ✅ the Release workflow requires `v<versionName>` |
| Anti-features | None expected. "All files access" is explained in the description |

**Steps:**
1. Finish section 1. Publish `v1.0.0` (section 4).
2. Create a GitLab account and fork <https://gitlab.com/fdroid/fdroiddata>.
3. In the fork, on a branch named after the app id, add `metadata/org.rafee_m.photo.yml` (with the final id in the file name and inside):
   ```yaml
   Categories:
     - Gallery
   License: GPL-3.0-only
   AuthorName: Rafee-M
   SourceCode: https://github.com/UpperPanda1/photo-organizer
   IssueTracker: https://github.com/UpperPanda1/photo-organizer/issues
   Changelog: https://github.com/UpperPanda1/photo-organizer/blob/HEAD/CHANGES.md

   AutoName: Photo Organizer

   RepoType: git
   Repo: https://github.com/UpperPanda1/photo-organizer.git
   Binaries: https://github.com/UpperPanda1/photo-organizer/releases/download/v%v/PhotoOrganizer-%v.apk

   Builds:
     - versionName: 1.0.0
       versionCode: 1
       commit: v1.0.0
       subdir: app
       gradle:
         - yes

   AllowedAPKSigningKeys: <your key's SHA-256 fingerprint, lower case, no colons>

   AutoUpdateMode: Version
   UpdateCheckMode: Tags ^v[0-9.]+$
   UpdateCheckData: 'gradle/libs.versions.toml|app-versionCode = "(\d+)"|.|app-versionName = "([^"]+)"'
   CurrentVersion: 1.0.0
   CurrentVersionCode: 1
   ```
   - `UpdateCheckData` is needed because the version is in the version catalog, not in `app/build.gradle.kts`, where F-Droid looks by default (format from the Build Metadata Reference: file, version-code pattern, `.` for the same file, version-name pattern).
   - `Binaries` + `AllowedAPKSigningKeys`: F-Droid publishes **your** signed APK after checking that its own build matches it, so users can move between the GitHub and F-Droid APKs without reinstalling. Leave both out to have F-Droid sign with its own key (to-do 5).
   - `License`: `GPL-3.0-only` because nothing in the repository says "or any later version"; write `GPL-3.0-or-later` if that is what you intend (and say so in the README).
   - Reviewers usually replace `commit: v1.0.0` with the commit's hash.
4. Check the recipe with F-Droid's tools (the Quick Start Guide shows the Docker image): `fdroid readmeta`, `fdroid rewritemeta org.rafee_m.photo`, `fdroid lint org.rafee_m.photo`, `fdroid checkupdates --allow-dirty org.rafee_m.photo`, `fdroid build org.rafee_m.photo`.
5. Commit as `New App: org.rafee_m.photo`, push, open a merge request to fdroiddata; its pipelines lint and build the recipe.
6. Answer the reviewers. After the merge the app appears in about 24 to 48 hours. Later releases need only section 4: `AutoUpdateMode` finds the new tag.

**Alternative:** a "Request for Packaging" at <https://gitlab.com/fdroid/rfp>, linking the repository; usually slower.

## 6. If F-Droid's build does not match ours

The Release workflow proves that two builds on GitHub's machines match; F-Droid's build server is the last unknown. If its build differs from the published APK, compare the two with `diffoscope` and try, one at a time, the fixes F-Droid's Reproducible Builds page names for what differs:

| What differs | Fix |
|---|---|
| `assets/dexopt/baseline.prof` or `.profm` | Disable the ART-profile tasks in `app/build.gradle.kts` (`tasks.whenTaskAdded { if (name.contains("ArtProfile")) enabled = false }`). Costs start-up speed (`docs/performance.md`) |
| `classes*.dex` | Add to `app/proguard-rules.pro`: `-keep class kotlinx.coroutines.CoroutineExceptionHandler` and `-keep class kotlinx.coroutines.internal.MainDispatcherFactory` (R8 turns `ServiceLoader` calls into a static list) |
| `resources.arsc` or resource files | Turn off `isShrinkResources` for release (F-Droid advises against the resource shrinker unless it saves a lot) |
| Anything, with a different JDK | Build with the JDK F-Droid uses (its server offers 21 and 25 on Debian Trixie, 17 on Bookworm); CI and the Release workflow use JDK 21 |
| `META-INF/version-control-info.textproto` | Build releases only from a clean tree at the tagged commit (the workflow does). Turning `vcsInfo` off is F-Droid's last resort |

Each fix is a code change: build files change, so follow `CLAUDE.md` (verify, compare the numbers) and release under a new version code.

## 7. Sources

Read 2026-12-12:
- Inclusion Policy: <https://f-droid.org/en/docs/Inclusion_Policy/>
- Submitting to F-Droid Quick Start Guide: <https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/>
- All About Descriptions, Graphics, and Screenshots: <https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/>
- Reproducible Builds: <https://f-droid.org/en/docs/Reproducible_Builds/>
- Build Metadata Reference (field syntax): <https://f-droid.org/en/docs/Build_Metadata_Reference/>
- Category "Gallery": <https://f-droid.org/en/categories/gallery/>
