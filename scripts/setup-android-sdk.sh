#!/usr/bin/env bash
# Prepares a machine without Android Studio (cloud container, CI image) to build this project:
# installs the Android command-line tools, accepts the SDK licences and writes local.properties.
# The SDK platform and build-tools themselves are downloaded by Gradle on the first build.
# Safe to re-run.
#
# Usage: scripts/setup-android-sdk.sh
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK_DIR="${ANDROID_HOME:-$HOME/android-sdk}"
REPO_URL="https://dl.google.com/android/repository"
SDKMANAGER="$SDK_DIR/cmdline-tools/latest/bin/sdkmanager"

if [[ ! -x "$SDKMANAGER" ]]; then
  echo "Installing Android command-line tools into $SDK_DIR"
  zip_name="$(curl -fsSL --retry 3 "$REPO_URL/repository2-3.xml" |
    grep -o 'commandlinetools-linux-[0-9]*_latest\.zip' | sort -t- -k3 -n | tail -1)"
  [[ -n "$zip_name" ]] || { echo "Could not find the command-line tools download" >&2; exit 1; }
  tmp="$(mktemp -d)"
  trap 'rm -rf "$tmp"' EXIT
  curl -fsSL --retry 3 -o "$tmp/tools.zip" "$REPO_URL/$zip_name"
  unzip -q "$tmp/tools.zip" -d "$tmp"
  mkdir -p "$SDK_DIR/cmdline-tools"
  mv "$tmp/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
fi

# Accepting the licences is what allows Gradle to download SDK packages by itself.
yes 2>/dev/null | "$SDKMANAGER" --licenses >/dev/null || true

echo "sdk.dir=$SDK_DIR" > "$PROJECT_DIR/local.properties"
echo "Android SDK ready at $SDK_DIR"
