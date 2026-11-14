---
name: verify-build
description: Use before saying work is done, fixed or passing, before committing, and whenever a build, lint, test or screenshot check fails in this project.
---

# Verify the build

## Run

```bash
scripts/verify.sh
```

It runs detekt, Android Lint, all tests, screenshot comparison and the release build, and keeps going after the first failure so one run shows everything. CI runs the same script. Done means `BUILD SUCCESSFUL` from this command — quote it.

## Read failures

| Failing task | Where to look | Usual fix |
|---|---|---|
| `:<module>:detekt` | Console lists file:line and rule | Fix the code. Rule exceptions go in `config/detekt/detekt.yml` with a reason. |
| `:app:lintDebug` | `app/build/reports/lint-results-debug.html` (or `.sarif`) | Fix the code or manifest. Warnings are errors. Exceptions go in `config/lint/lint.xml` with a reason. |
| `:app:testDebugUnitTest` | `app/build/test-results/testDebugUnitTest/*.xml` | Use `superpowers:systematic-debugging`. Never weaken the test. |
| `:app:verifyRoborazziDebug` | `app/build/outputs/roborazzi/*_compare.png` | Intended change: `./gradlew :app:recordRoborazziDebug`, **look at the images**, commit them. Unintended: fix the UI. |
| `:app:minifyReleaseWithR8` | Console | Add a keep rule to `app/proguard-rules.pro` only for what the error names. |
| Dependency resolution, `404`/`429` | Console | `setup-android-sdk` skill, steps 2–3. |

Print failed tests quickly:

```bash
python3 - <<'PY'
import glob, re
for f in glob.glob('**/build/test-results/**/*.xml', recursive=True):
    s = open(f).read()
    for m in re.finditer(r'<testcase name="([^"]+)"[^>]*>\s*<failure message="([^"]{0,300})', s):
        print(f.split('/')[-1], m.group(1), '|', m.group(2))
PY
```

## Before reporting

- State what was **not** verified: nothing runs on a device or emulator in the cloud container, and the release APK is built but never launched.
- For a behaviour change, confirm the new test fails without the change.
