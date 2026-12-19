#!/usr/bin/env bash
# Captures the current screen of a connected device as PNG plus its UI Automator hierarchy.
# Files go to OUTPUT/manufacturer/model/android-VERSION-api-N/SCREEN.png (and SCREEN.xml),
# and a line is appended to that directory's index.tsv with the foreground activity.
# Usage: bash tools/device-streaming/capture.sh -s SERIAL [--output DIR] SCREEN_NAME
set -euo pipefail
source "$(dirname "$0")/common.sh"

DS_SERIAL="${DS_SERIAL:-}"
NAME=""
while (( $# > 0 )); do
    case "$1" in
        -s) DS_SERIAL=$2; shift 2 ;;
        --output) DS_OUTPUT=$2; shift 2 ;;
        -h|--help) sed -n '2,5p' "$0"; exit 0 ;;
        *) NAME=$1; shift ;;
    esac
done
[[ -n "$DS_SERIAL" && -n "$NAME" ]] || ds_die "usage: capture.sh -s SERIAL SCREEN_NAME"
ds_require

dir="$(ds_device_dir)"
mkdir -p "$dir"
name="$(ds_slug "$NAME")"
png="$dir/$name.png"

ds_adb exec-out screencap -p > "$png.tmp"
# A valid PNG starts with the 8-byte signature; anything else is an error message or a blocked capture.
if [[ "$(head -c 8 "$png.tmp" | od -An -tx1 | tr -d ' \n')" != 89504e470d0a1a0a ]]; then
    rm -f "$png.tmp"
    ds_die "screencap did not return a PNG for $name (the screen may be protected)"
fi
mv "$png.tmp" "$png"

if ds_adb shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1; then
    ds_adb exec-out cat /sdcard/window.xml > "$dir/$name.xml"
    ds_adb shell rm -f /sdcard/window.xml >/dev/null 2>&1 || true
else
    ds_log "UI Automator dump failed for $name"
fi

activity="$(ds_adb shell dumpsys activity activities 2>/dev/null | tr -d '\r' \
    | grep -m1 -E 'topResumedActivity|mResumedActivity|ResumedActivity' | grep -oE '[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+' | head -1 || true)"
[[ -f "$dir/index.tsv" ]] || printf 'screen\tfile\tforeground_activity\tbuild_fingerprint\tcaptured_at\n' > "$dir/index.tsv"
printf '%s\t%s\t%s\t%s\t%s\n' "$name" "$name.png" "${activity:-unknown}" "$(ds_prop ro.build.fingerprint)" \
    "$(date -u +%Y-%m-%dT%H:%M:%SZ)" >> "$dir/index.tsv"
ds_log "Saved $png (${activity:-unknown activity})"
printf '%s\n' "$png"
