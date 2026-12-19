#!/usr/bin/env bash
# One short end-to-end session on one remote device: reserve, connect, verify adb,
# install the demo APK, capture every requested screen, probe manufacturer settings,
# then release the device. The device is released on exit, even after an error or Ctrl+C.
# Usage: bash tools/device-streaming/session.sh [--project ID] [--screens LIST] [--no-install] CODENAME/API
# Build the APK first: bash tools/build-debug.sh --mode demo
set -euo pipefail
DIR="$(cd "$(dirname "$0")" && pwd)"
source "$DIR/common.sh"

SCREENS="notification-access,notification-access-app,battery-optimization,battery-optimization-request,app-info,app-battery,autostart,maker-battery,app-home,app-settings"
INSTALL=true
MODEL=""
while (( $# > 0 )); do
    case "$1" in
        --project) DS_PROJECT=$2; shift 2 ;;
        --screens) SCREENS=$2; shift 2 ;;
        --no-install) INSTALL=false; shift ;;
        -h|--help) sed -n '2,6p' "$0"; exit 0 ;;
        *) MODEL=$1; shift ;;
    esac
done
[[ "$MODEL" == */* ]] || ds_die "give a CODENAME/API from discover.sh"
ds_require
APK="$DS_ROOT/build/outputs/line-notification-enhancer-debug.apk"
[[ "$INSTALL" == false || -f "$APK" ]] || ds_die "APK not found: $APK (run bash tools/build-debug.sh --mode demo first)"

RESERVATION=""
started=$(date +%s)
cleanup() {
    local status=$?
    if [[ -n "$RESERVATION" ]]; then
        bash "$DIR/release.sh" --project "$DS_PROJECT" "$RESERVATION" || ds_log "RELEASE FAILED: run release.sh --all now"
    fi
    ds_log "Session time: $(( ($(date +%s) - started) / 60 )) min $(( ($(date +%s) - started) % 60 )) s"
    exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT TERM

SERIAL=""
connect_out="$(mktemp)"
bash "$DIR/connect.sh" --project "$DS_PROJECT" "$MODEL" > "$connect_out" || true
eval "$(grep -E '^(RESERVATION|SERIAL)=[A-Za-z0-9_.:-]+$' "$connect_out")"
rm -f "$connect_out"
[[ -n "$SERIAL" ]] || ds_die "no adb connection to $MODEL"
DS_SERIAL="$SERIAL"
export DS_SERIAL DS_PROJECT
dir="$(ds_device_dir)"
mkdir -p "$dir"
report="$dir/session-report.txt"

{
    echo "Model requested: $MODEL   Reservation: $RESERVATION   Serial: $SERIAL"
    echo "Device: $(ds_prop ro.product.manufacturer) $(ds_prop ro.product.model) ($(ds_prop ro.product.device))"
    echo "Android: $(ds_prop ro.build.version.release) (API $(ds_prop ro.build.version.sdk)), build $(ds_prop ro.build.display.id)"
    echo "Skin: miui=$(ds_prop ro.miui.ui.version.name) hyperos=$(ds_prop ro.mi.os.version.name) oneui=$(ds_prop ro.build.version.oneui) coloros=$(ds_prop ro.build.version.opporom) oplus=$(ds_prop ro.build.version.oplusrom) vivo=$(ds_prop ro.vivo.os.build.display.id)"
    echo "Locale: $(ds_prop persist.sys.locale) $(ds_prop ro.product.locale)"
    echo "adb shell id: $(ds_adb shell id | tr -d '\r')"
    echo
} > "$report"

ds_log "Verifying UI Automator"
if ds_adb shell uiautomator dump /sdcard/window.xml 2>&1 | tr -d '\r' | tee -a "$report" | grep -q 'dumped'; then
    echo "UI Automator: OK" >> "$report"
else
    echo "UI Automator: FAILED" >> "$report"
fi

if [[ "$INSTALL" == true ]]; then
    ds_log "Installing demo APK"
    if out="$(ds_adb install -r -g "$APK" 2>&1)"; then
        echo "APK install: OK" >> "$report"
    else
        printf 'APK install: FAILED\n%s\n' "$out" >> "$report"
        ds_log "APK install failed: $out"
    fi
fi

IFS=',' read -r -a screen_list <<< "$SCREENS"
for screen in "${screen_list[@]}"; do
    ds_log "Screen: $screen"
    ds_adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1 || true
    if opened="$(bash "$DIR/open-screen.sh" -s "$SERIAL" "$screen")"; then
        if bash "$DIR/capture.sh" -s "$SERIAL" "$screen" >/dev/null; then
            echo "$screen: captured (${opened#OPENED })" >> "$report"
        else
            echo "$screen: opened but capture failed" >> "$report"
        fi
    else
        echo "$screen: UNSUPPORTED on this device (no candidate opened)" >> "$report"
    fi
done
ds_adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1 || true

ds_log "Probing manufacturer settings packages"
{
    echo
    echo "Manufacturer settings activities (names matching start/battery/power/background/sleep):"
    for pkg in $(ds_adb shell pm list packages 2>/dev/null | tr -d '\r' | sed 's/^package://' \
        | grep -E '^com\.(miui\.(securitycenter|powerkeeper)|coloros\.(safecenter|oppoguardelf)|oplus\.(safecenter|battery)|oneplus\.security|vivo\.(permissionmanager|abe)|iqoo\.(secure|powersaving)|samsung\.android\.lool)$' || true); do
        ds_adb shell dumpsys package "$pkg" 2>/dev/null | tr -d '\r' | grep -oE "$pkg/[A-Za-z0-9_.\$]+" | sort -u \
            | grep -iE 'auto|start|battery|power|bg|background|sleep|launch' | sed 's/^/  /' || true
    done
} >> "$report"
ds_log "Report: $report"
cat "$report" >&2
