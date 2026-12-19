#!/usr/bin/env bash
# Install with the SDK's adb even when platform-tools is absent from PATH.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=tools/adb-device-selection.sh
source "$SCRIPT_DIR/adb-device-selection.sh"
cd "$SCRIPT_DIR/.."

MODE="demo"
if [[ "${1:-}" == "--mode" ]]; then
    [[ $# -ge 2 ]] || { echo "--mode needs demo, production, or local" >&2; exit 1; }
    MODE=$2; shift 2
fi
[[ "$MODE" == "demo" || "$MODE" == "production" || "$MODE" == "local" ]] || {
    echo "Invalid mode: $MODE (expected demo, production, or local)" >&2; exit 1;
}

if [[ "${1:-}" == "--help" ]]; then
    echo "Usage: bash tools/install-debug.sh [--mode demo|production|local] [--check | -s DEVICE_SERIAL]"
    echo "--check validates adb and the APK without connecting to a device."
    exit 0
fi

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
ADB="$SDK/platform-tools/adb"
if [[ ! -x "$ADB" ]]; then
    ADB=$(command -v adb || true)
fi
if [[ -z "$ADB" ]]; then
    echo "adb not found. Install Android SDK Platform-Tools with Android Studio's SDK Manager." >&2
    echo "Set ANDROID_SDK_ROOT to the SDK directory that contains platform-tools/adb." >&2
    exit 1
fi

if [[ "$MODE" == "demo" ]]; then
    APK="build/outputs/line-notification-enhancer-debug.apk"
elif [[ "$MODE" == "local" ]]; then
    APK="build/outputs/line-notification-enhancer-local.apk"
else
    APK="build/outputs/line-notification-enhancer-production.apk"
fi
if [[ ! -f "$APK" ]]; then
    echo "APK not found: $APK. Run: bash tools/build-debug.sh --mode $MODE" >&2
    exit 1
fi

if [[ "${1:-}" == "--check" ]]; then
    "$ADB" version
    echo "APK found: $APK"
    exit 0
fi

if [[ $# -ne 0 && ( $# -ne 2 || "${1:-}" != "-s" || -z "${2:-}" ) ]]; then
    echo "Usage: bash tools/install-debug.sh [--mode demo|production|local] [--check | -s DEVICE_SERIAL]" >&2
    exit 1
fi

adb_args=("$@")

# An explicit serial (or ANDROID_SERIAL, which adb handles itself) always wins.
# Otherwise, scope the command when possible so `adb install` never fails with
# the opaque "more than one device/emulator" message.
if [[ $# -eq 0 && -z "${ANDROID_SERIAL:-}" ]]; then
    if serial="$(select_device "$ADB")"; then
        adb_args=(-s "$serial")
        echo "Using device: $serial"
    else
        status=$?
        if [[ $status -eq 2 ]]; then
            echo "Choose one with: bash tools/install-debug.sh -s DEVICE_SERIAL" >&2
        fi
        exit "$status"
    fi
fi

exec "$ADB" "${adb_args[@]}" install -r "$APK"
