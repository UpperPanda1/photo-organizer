# CI and test APKs

Workflow: [`.github/workflows/ci.yml`](../.github/workflows/ci.yml).

## What runs, and when

| Event | What happens |
|---|---|
| Push to any branch | One job: `scripts/verify.sh` (detekt, Android Lint, all tests, screenshot comparison, release build) plus the two installable APKs, in one Gradle run. |
| Pull request from a fork | The same job. |
| Pull request from a branch of this repository | Nothing extra: the push build of that branch already reports its checks on the same commits. |
| Run workflow (Actions tab) | The same job, on demand. |

A newer push to a branch cancels the older build of that branch.

After the gate, a step **Report tests, Lint and code size** (`scripts/report-metrics.sh`, also when the gate failed) prints the test count per module, Android Lint issues per category and the release `classes.dex` size into the run's log: the numbers `handoff.md` §3 compares against, readable without downloading an artifact.

**Gradle cache**: the MIT-licensed `basic` provider of `gradle/actions/setup-gradle` (the default provider is a proprietary component). It is saved after pushes to any branch here, not only `main`, because the work happens on long-lived branches; pull requests only read it. Measured on 2026-11-15: a cold run took about 12 minutes; the next run with the cache, after a docs-only change, 1 min 23 s.

**The saved cache is frozen until the build files change** (checked 2026-11-16 in run 43843388208): the `basic` provider keys the entry on a hash of the Gradle files; when that key exists it is restored and never saved again ("Entry not saved: entry with key already exists"). New commits therefore reuse the task outputs of the first build with those build files and slowly get fewer cache hits (that run: 195 tasks executed, 126 from cache; 3 min in all). Builds stay correct. If run times creep up, cache `~/.gradle/caches/build-cache-1` separately with `actions/cache`, key `…-${{ github.sha }}` and a `restore-keys` prefix, so every push saves fresh outputs; or touch a build file to start a new entry.

## Which APK to install

Each successful run has two artifacts (kept 14 days), on the run's page under **Artifacts**:

| Artifact | Install it to | Notes |
|---|---|---|
| `photo-organizer-benchmark-apk` | **Try the app and judge its speed.** | The release build (R8, not debuggable, with its start-up profile), signed with a debug key. App id `org.rafee_m.photo.benchmark`, so it sits next to the other builds. |
| `photo-organizer-debug-apk` | Debug with Android Studio. | Much slower than release: no R8, no profile, debuggable (the runtime skips most optimisations). Do not judge performance with it. App id `org.rafee_m.photo.debug`. |

The first start after installing is the slowest: Android compiles the start-up profile in the background (usually while the phone is idle and charging), so start-up gets faster after that.

## Optional: one signature for every test APK

Without setup, every CI machine makes its own debug key, so each build's APK has a different signature: Android refuses to install it over the previous one, and uninstalling deletes the app's sessions. To give every build the same key:

1. On your computer, create a keystore (these are Android's standard debug-key values, not secrets):

   ```bash
   keytool -genkeypair -keystore test-signing.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```

2. Encode it:

   ```bash
   base64 -w0 test-signing.keystore > test-signing.keystore.b64
   ```

3. In the repository on GitHub: **Settings → Secrets and variables → Actions → New repository secret**, name `TEST_SIGNING_KEYSTORE`, value: the content of `test-signing.keystore.b64`. Then delete the `.b64` file; keep the keystore somewhere safe.

The workflow then signs the benchmark and debug APKs with it. Keep the keystore out of the repository (`.gitignore` already excludes `*.keystore`). It is only for test builds; F-Droid builds and signs releases itself.

## Releases

`.github/workflows/release.yml` builds, checks, signs and publishes the release APK for a tag `v<versionName>`; how to use it, the four secrets it needs and the F-Droid side are in [`RELEASE.md`](../RELEASE.md). Unlike `ci.yml` it does not reuse Gradle's build cache, and it builds twice to prove the APK is reproducible.

## Not set up yet

- **Device tests on an emulator** and **generating the app's own baseline profile** (both need an emulator; GitHub's Linux runners can run one). See `docs/performance.md`.
