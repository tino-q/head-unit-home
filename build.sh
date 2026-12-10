#!/bin/sh
set -eu
cd "$(dirname "$0")"
# Optional local JDK, used only when JAVA_HOME is not set.
if [ -z "${JAVA_HOME:-}" ] && [ -d "$HOME/.cache/launcher-tools/jdk/Contents/Home" ]; then
    export JAVA_HOME="$HOME/.cache/launcher-tools/jdk/Contents/Home"
fi
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
./gradlew --console=plain assembleDebug
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk dist/head-unit-home.apk
printf '\nAPK: %s/dist/head-unit-home.apk\n' "$PWD"
