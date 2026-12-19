#!/usr/bin/env bash
# Shared settings for the Android Device Streaming helper scripts. Source this file; do not run it.

DS_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DS_SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
DS_ADB="$DS_SDK/platform-tools/adb"
[[ -x "$DS_ADB" ]] || DS_ADB="$(command -v adb || true)"
DS_CLI="${ANDROID_CLI:-}"
if [[ -z "$DS_CLI" ]]; then
    if command -v android >/dev/null 2>&1; then DS_CLI="$(command -v android)"
    elif [[ -x "$HOME/.android/bin/android-cli" ]]; then DS_CLI="$HOME/.android/bin/android-cli"
    fi
fi
# The Google Cloud project used for streaming. Override with DS_PROJECT or --project.
DS_PROJECT="${DS_PROJECT:-line-notification-enhancer}"
DS_APP_ID="${DS_APP_ID:-cc.holey.linenotificationenhancer.debug}"
DS_LISTENER="$DS_APP_ID/cc.holey.linenotificationenhancer.LineNotificationService"
DS_OUTPUT="${DS_OUTPUT:-$DS_ROOT/docs/manufacturer-settings/screenshots}"

ds_die() { printf 'ERROR: %s\n' "$*" >&2; exit 1; }
ds_log() { printf '[%s] %s\n' "$(date +%H:%M:%S)" "$*" >&2; }

ds_require() {
    [[ -n "$DS_ADB" && -x "$DS_ADB" ]] || ds_die "adb not found; install SDK Platform-Tools or set ANDROID_SDK_ROOT"
    [[ -n "$DS_CLI" && -x "$DS_CLI" ]] || ds_die "Android CLI not found; see docs/manufacturer-settings/README.md"
}

# Runs the Android CLI against the existing SDK so it reuses the installed adb.
# ANDROID_HOME is used instead of --sdk: with --sdk the background connection process failed to start.
ds_cli() { ANDROID_HOME="$DS_SDK" ANDROID_SDK_ROOT="$DS_SDK" "$DS_CLI" "$@"; }
ds_remote() { ds_cli device remote --project="$DS_PROJECT" "$@"; }

ds_adb() { "$DS_ADB" -s "$DS_SERIAL" "$@"; }
ds_prop() { ds_adb shell getprop "$1" 2>/dev/null | tr -d '\r'; }

# Lower-case, filesystem-safe name.
ds_slug() { printf '%s' "$*" | tr '[:upper:]' '[:lower:]' | sed -E 's/[^a-z0-9.]+/-/g; s/^-+|-+$//g'; }

# Directory for this device: OUTPUT/manufacturer/model/android-VERSION (API N, build).
ds_device_dir() {
    local maker model release sdk
    maker="$(ds_slug "$(ds_prop ro.product.manufacturer)")"
    model="$(ds_slug "$(ds_prop ro.product.model)")"
    release="$(ds_prop ro.build.version.release)"
    sdk="$(ds_prop ro.build.version.sdk)"
    printf '%s/%s/%s/android-%s-api-%s' "$DS_OUTPUT" "$maker" "$model" "$release" "$sdk"
}
