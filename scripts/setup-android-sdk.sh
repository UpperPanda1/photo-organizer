#!/usr/bin/env bash
# Prepares a machine without Android Studio (cloud container, CI image) to build this project:
# installs the Android command-line tools, the SDK platform and build-tools, and writes local.properties.
# Safe to re-run.
#
# Usage: scripts/setup-android-sdk.sh
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK_DIR="${ANDROID_HOME:-$HOME/android-sdk}"
REPO_URL="https://dl.google.com/android/repository"
SDKMANAGER="$SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
# The build-tools version the Android Gradle Plugin in use asks for; the build error names it if this is stale.
BUILD_TOOLS_VERSION="36.0.0"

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

# Install what the build needs and accept its licences. (Newer command-line tools ignore
# `sdkmanager --licenses`, so Gradle can no longer be left to download these by itself.)
compile_sdk="$(sed -n 's/^android-compileSdk = "\(.*\)"/\1/p' "$PROJECT_DIR/gradle/libs.versions.toml")"
# Recent platforms are published as "android-<n>.0", older ones as "android-<n>"; take whichever exists.
installed=""
for platform in "android-${compile_sdk}.0" "android-${compile_sdk}"; do
  yes 2>/dev/null | "$SDKMANAGER" "platforms;$platform" >/dev/null 2>&1 || true
  if [[ -d "$SDK_DIR/platforms/$platform" ]]; then installed="$platform"; break; fi
done
[[ -n "$installed" ]] || { echo "SDK platform ${compile_sdk} could not be installed" >&2; exit 1; }
yes 2>/dev/null | "$SDKMANAGER" "build-tools;${BUILD_TOOLS_VERSION}" >/dev/null 2>&1 || true
[[ -d "$SDK_DIR/build-tools/${BUILD_TOOLS_VERSION}" ]] || { echo "Build-tools ${BUILD_TOOLS_VERSION} could not be installed" >&2; exit 1; }

echo "sdk.dir=$SDK_DIR" > "$PROJECT_DIR/local.properties"
echo "Android SDK ready at $SDK_DIR"
