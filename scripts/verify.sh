#!/usr/bin/env bash
# The one verification command. CI runs exactly this; run it before saying anything is done.
#   check                 detekt (style + static analysis), Android Lint, all unit/UI tests
#   verifyRoborazziDebug  screenshots still match app/src/test/screenshots
#   assembleRelease       the minified (R8) release build still builds
# Extra Gradle arguments are passed through, e.g. scripts/verify.sh --offline
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
exec ./gradlew check verifyRoborazziDebug :app:assembleRelease --continue "$@"
