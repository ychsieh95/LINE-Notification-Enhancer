#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
APP_ID="cc.holey.linenotificationenhancer.debug"
COMPONENT="$APP_ID/cc.holey.linenotificationenhancer.ScreenshotDemoActivity"
ALL_SCENARIOS="home,conversations,conversation-detail,settings,themes,notification-layout,app-icons,theme-technology,theme-lovebirds"
SCENARIOS="$ALL_SCENARIOS"
LOCALE="all"
OUTPUT="$ROOT/docs/store-listing/screenshots"
AVD=""
SERIAL=""
NO_START=false
KEEP_EMULATOR=false
TIMEOUT=180
STARTED_PID=""
EMULATOR_LOG=""
OLD_ACCELEROMETER=""
OLD_ROTATION=""

usage() {
    cat <<'EOF'
Usage: docs/store-listing/screenshots/capture.sh [options]
  --avd NAME             Start or select this existing AVD.
  --serial SERIAL        Use this already-running emulator (never a phone).
  --output DIRECTORY     PNG root (default: docs/store-listing/screenshots).
                         Each locale is written to its own subdirectory.
  --locale all|zh-TW|en-US
                         Capture both languages or one locale (default: all).
  --scenarios LIST       Comma-separated subset: home,conversations,
                         conversation-detail,settings,themes,
                         notification-layout,app-icons,theme-technology,
                         theme-lovebirds.
  --no-start             Do not start an emulator; requires --serial.
  --keep-emulator        Keep an emulator started by this script running.
  --timeout SECONDS      Boot/readiness timeout (default: 180).
  --help                 Show this help.

The script builds the isolated debug app, installs it, opens fictional demo
scenarios without tapping, waits for an accessibility readiness marker, and
validates every PNG. The notifications scenario is omitted because this app
has no in-app notifications page.
EOF
}

die() { printf 'ERROR: %s\n' "$*" >&2; exit 1; }
cleanup() {
    local status=$?
    if [[ -n "$SERIAL" && -n "$OLD_ACCELEROMETER" ]]; then
        "$ADB" -s "$SERIAL" shell settings put system accelerometer_rotation "$OLD_ACCELEROMETER" >/dev/null 2>&1 || true
        "$ADB" -s "$SERIAL" shell settings put system user_rotation "$OLD_ROTATION" >/dev/null 2>&1 || true
    fi
    if [[ -n "$STARTED_PID" && "$KEEP_EMULATOR" == false && -n "$SERIAL" ]]; then
        "$ADB" -s "$SERIAL" emu kill >/dev/null 2>&1 || true
        wait "$STARTED_PID" 2>/dev/null || true
    fi
    exit "$status"
}
trap cleanup EXIT INT TERM

while (($#)); do
    case "$1" in
        --avd) [[ $# -ge 2 ]] || die "--avd needs a value"; AVD=$2; shift 2 ;;
        --serial) [[ $# -ge 2 ]] || die "--serial needs a value"; SERIAL=$2; shift 2 ;;
        --output) [[ $# -ge 2 ]] || die "--output needs a value"; OUTPUT=$2; shift 2 ;;
        --locale) [[ $# -ge 2 ]] || die "--locale needs a value"; LOCALE=$2; shift 2 ;;
        --scenarios) [[ $# -ge 2 ]] || die "--scenarios needs a value"; SCENARIOS=$2; shift 2 ;;
        --timeout) [[ $# -ge 2 ]] || die "--timeout needs a value"; TIMEOUT=$2; shift 2 ;;
        --no-start) NO_START=true; shift ;;
        --keep-emulator) KEEP_EMULATOR=true; shift ;;
        --help|-h) usage; exit 0 ;;
        *) die "unknown argument: $1 (use --help)" ;;
    esac
done

[[ "$LOCALE" == all || "$LOCALE" == zh-TW || "$LOCALE" == en-US ]] || die "unsupported locale: $LOCALE"
[[ "$TIMEOUT" =~ ^[1-9][0-9]*$ ]] || die "--timeout must be a positive integer"
[[ -n "$SCENARIOS" ]] || die "--scenarios cannot be empty"
IFS=',' read -r -a scenario_list <<< "$SCENARIOS"
declare -A filenames=( [home]="01-home.png" [conversations]="02-conversations.png"
    [conversation-detail]="03-conversation-detail.png" [settings]="04-settings.png"
    [themes]="05-themes.png" [notification-layout]="06-notification-layout.png"
    [app-icons]="07-app-icons.png" [theme-technology]="08-theme-technology.png"
    [theme-lovebirds]="09-theme-lovebirds.png" )
for scenario in "${scenario_list[@]}"; do
    [[ -n "${filenames[$scenario]:-}" ]] || die "unsupported scenario: $scenario"
done
[[ "$NO_START" == false || -n "$SERIAL" ]] || die "--no-start requires --serial"
[[ -z "$SERIAL" || -z "$AVD" ]] || die "use either --serial or --avd, not both"

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
ADB="$SDK/platform-tools/adb"
EMULATOR="$SDK/emulator/emulator"
[[ -x "$ADB" ]] || ADB="$(command -v adb || true)"
[[ -n "$ADB" && -x "$ADB" ]] || die "adb not found; set ANDROID_SDK_ROOT or ANDROID_HOME"
if [[ -z "$SERIAL" ]]; then
    [[ -n "$AVD" ]] || die "select an emulator explicitly with --avd or --serial"
    [[ -x "$EMULATOR" ]] || EMULATOR="$(command -v emulator || true)"
    [[ -n "$EMULATOR" && -x "$EMULATOR" ]] || die "emulator not found in the selected SDK or PATH"
    "$EMULATOR" -list-avds | grep -Fxq "$AVD" || die "AVD '$AVD' does not exist; list AVDs with: $EMULATOR -list-avds"
    mapfile -t adb_device_lines < <("$ADB" devices | tail -n +2)
    matching_serials=()
    for line in "${adb_device_lines[@]}"; do
        read -r candidate device_state _ <<< "$line"
        [[ "$candidate" == emulator-* && "$device_state" == device ]] || continue
        running_avd="$($ADB -s "$candidate" emu avd name 2>/dev/null | sed -n '1{s/\r$//;p;}')"
        if [[ "$running_avd" == "$AVD" ]]; then matching_serials+=("$candidate"); fi
    done
    if ((${#matching_serials[@]} > 1)); then
        die "multiple running emulators use AVD '$AVD'; select one with --serial"
    elif ((${#matching_serials[@]} == 1)); then
        SERIAL="${matching_serials[0]}"
        printf 'Using running AVD %s as %s.\n' "$AVD" "$SERIAL"
    else
        for port in $(seq 5554 2 5682); do
            candidate="emulator-$port"
            if ! printf '%s\n' "${adb_device_lines[@]}" | awk '{print $1}' | grep -Fxq "$candidate"; then SERIAL=$candidate; break; fi
        done
        [[ -n "$SERIAL" ]] || die "no free emulator console port is available"
        printf 'Starting AVD %s as %s...\n' "$AVD" "$SERIAL"
        EMULATOR_LOG="${TMPDIR:-/tmp}/line-enhancer-emulator-${SERIAL}.log"
        "$EMULATOR" -avd "$AVD" -port "${SERIAL#emulator-}" -no-snapshot-save -no-boot-anim >"$EMULATOR_LOG" 2>&1 &
        STARTED_PID=$!
    fi
fi

deadline=$((SECONDS + TIMEOUT))
while ((SECONDS < deadline)); do
    if [[ -n "$STARTED_PID" ]] && ! kill -0 "$STARTED_PID" 2>/dev/null; then
        printf 'Emulator process exited before boot. Log: %s\n' "$EMULATOR_LOG" >&2
        tail -40 "$EMULATOR_LOG" >&2 || true
        die "AVD '$AVD' failed to start"
    fi
    state="$($ADB -s "$SERIAL" get-state 2>/dev/null || true)"
    boot="$($ADB -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    [[ "$state" == device && "$boot" == 1 ]] && break
    sleep 2
done
[[ "${state:-}" == device && "${boot:-}" == 1 ]] || die "emulator $SERIAL did not finish booting in ${TIMEOUT}s"
[[ "$($ADB -s "$SERIAL" shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || die "$SERIAL is not an emulator; physical devices are never accepted"

printf 'Building debug APK...\n'
(cd "$ROOT" && bash tools/build-debug.sh)
APK="$ROOT/build/outputs/line-notification-enhancer-debug.apk"
[[ -s "$APK" ]] || die "debug APK was not created at $APK"
"$ADB" -s "$SERIAL" install -r "$APK" >/dev/null || die "APK installation failed on $SERIAL"
mkdir -p "$OUTPUT"
OLD_ACCELEROMETER="$($ADB -s "$SERIAL" shell settings get system accelerometer_rotation | tr -d '\r')"
OLD_ROTATION="$($ADB -s "$SERIAL" shell settings get system user_rotation | tr -d '\r')"
"$ADB" -s "$SERIAL" shell settings put system accelerometer_rotation 0 >/dev/null
"$ADB" -s "$SERIAL" shell settings put system user_rotation 0 >/dev/null

if [[ "$LOCALE" == all ]]; then locales=(en-US zh-TW); else locales=("$LOCALE"); fi
captured=0
for locale in "${locales[@]}"; do
    locale_output="$OUTPUT/$locale"
    mkdir -p "$locale_output"
    for scenario in "${scenario_list[@]}"; do
        page=$scenario; extras=()
        case "$scenario" in
            theme-technology) page=conversations; extras=(--es preset technology --es theme dark) ;;
            theme-lovebirds) page=themes; extras=(--es preset lovebirds) ;;
        esac
        marker="screenshot-ready:$page"
        "$ADB" -s "$SERIAL" shell am force-stop "$APP_ID"
        start_output="$($ADB -s "$SERIAL" shell am start -W -n "$COMPONENT" --es scenario "$page" --es locale "$locale" "${extras[@]}" 2>&1)" || die "could not start '$locale/$scenario': $start_output"
        deadline=$((SECONDS + 30)); ready=false
        while ((SECONDS < deadline)); do
            remote="/data/local/tmp/line-enhancer-window.xml"
            "$ADB" -s "$SERIAL" shell uiautomator dump "$remote" >/dev/null 2>&1 || true
            if "$ADB" -s "$SERIAL" shell cat "$remote" 2>/dev/null | grep -Fq "$marker"; then ready=true; break; fi
            sleep 1
        done
        [[ "$ready" == true ]] || die "scenario '$locale/$scenario' did not report ready state"
        sleep 1
        file="$locale_output/${filenames[$scenario]}"
        "$ADB" -s "$SERIAL" exec-out screencap -p > "$file"
        dimensions="$(python3 - "$file" <<'PY'
import struct, sys
p = open(sys.argv[1], 'rb').read(24)
if len(p) != 24 or p[:8] != b'\x89PNG\r\n\x1a\n' or p[12:16] != b'IHDR':
    raise SystemExit(1)
w, h = struct.unpack('>II', p[16:24])
if w < 1 or h < 1 or h <= w:
    raise SystemExit(2)
print(f'{w}x{h}')
PY
)" || die "invalid or non-portrait PNG for '$locale/$scenario': $file"
        printf 'OK  %-28s %s  %s\n' "$locale/$scenario" "$dimensions" "$file"
        captured=$((captured + 1))
    done
done

printf 'Captured %d screenshot(s) from %s with fictional %s fixtures.\n' "$captured" "$SERIAL" "$LOCALE"
