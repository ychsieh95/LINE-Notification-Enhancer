#!/usr/bin/env bash
# Opens a named settings or app screen on a connected device.
# Manufacturer screens are tried from a candidate list; nothing is assumed to exist.
# The script prints which intent or component opened, or exits 2 when no candidate works.
# Usage: bash tools/device-streaming/open-screen.sh -s SERIAL SCREEN
# Screens: notification-access, notification-access-app, battery-optimization,
#          battery-optimization-request, app-info, app-battery, autostart, maker-battery,
#          app-home, app-settings, app-conversations
set -euo pipefail
source "$(dirname "$0")/common.sh"

DS_SERIAL="${DS_SERIAL:-}"
SCREEN=""
while (( $# > 0 )); do
    case "$1" in
        -s) DS_SERIAL=$2; shift 2 ;;
        -h|--help) sed -n '2,9p' "$0"; exit 0 ;;
        *) SCREEN=$1; shift ;;
    esac
done
[[ -n "$DS_SERIAL" && -n "$SCREEN" ]] || ds_die "usage: open-screen.sh -s SERIAL SCREEN"
ds_require

PKG="$DS_APP_ID"
SDK_INT="$(ds_prop ro.build.version.sdk)"
MAKER="$(ds_prop ro.product.manufacturer | tr '[:upper:]' '[:lower:]')"

# Starts an activity; fails when am reports an error (missing, not exported, or blocked).
try_start() {
    local out
    out="$(ds_adb shell am start -W "$@" 2>&1 | tr -d '\r')" || true
    if grep -qiE 'Error|Exception|does not exist|unable to resolve|not exported|Permission Denial' <<<"$out"; then
        ds_log "  not available: $* -> $(grep -m1 -iE 'Error|Exception|Denial' <<<"$out")"
        return 1
    fi
    sleep 2
    ds_log "  opened: $*"
    printf 'OPENED %s\n' "$*"
}

# Starts the first candidate component that exists and opens.
try_components() {
    local comp
    for comp in "$@"; do
        ds_adb shell pm list packages "${comp%%/*}" 2>/dev/null | tr -d '\r' | grep -qx "package:${comp%%/*}" || {
            ds_log "  package missing: ${comp%%/*}"; continue; }
        try_start -n "$comp" && return 0
    done
    return 1
}

# Taps the first on-screen node whose text or description matches the regex.
tap_text() {
    local regex=$1 xml bounds
    xml="$(mktemp)"
    ds_adb shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1 || { rm -f "$xml"; return 1; }
    ds_adb exec-out cat /sdcard/window.xml > "$xml"
    bounds="$(python3 -I - "$xml" "$regex" <<'PY'
import re, sys, xml.etree.ElementTree as ET
pattern = re.compile(sys.argv[2], re.I)
for node in ET.parse(sys.argv[1]).iter('node'):
    label = (node.get('text') or '') + ' ' + (node.get('content-desc') or '')
    if label.strip() and pattern.search(label):
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds')))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)"
    rm -f "$xml"
    [[ -n "$bounds" ]] || { ds_log "  no on-screen text matches /$regex/"; return 1; }
    # shellcheck disable=SC2086
    ds_adb shell input tap $bounds
    sleep 2
    ds_log "  tapped /$regex/ at $bounds"
}

demo() { try_start -n "$PKG/cc.holey.linenotificationenhancer.ScreenshotDemoActivity" --es scenario "$1" --es locale "${DS_LOCALE:-en-US}"; }

case "$SCREEN" in
    notification-access)
        try_start -a android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS ;;
    notification-access-app)
        (( SDK_INT >= 30 )) || { ds_log "needs API 30+"; exit 2; }
        try_start -a android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS \
            --es android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME "$DS_LISTENER" ;;
    battery-optimization)
        try_start -a android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS ;;
    battery-optimization-request)
        try_start -a android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS -d "package:$PKG" ;;
    app-info)
        try_start -a android.settings.APPLICATION_DETAILS_SETTINGS -d "package:$PKG" ;;
    app-battery)
        # Per-app battery page (Allow background usage / Unrestricted, Sleeping apps, etc.).
        try_start -a android.settings.APPLICATION_DETAILS_SETTINGS -d "package:$PKG" \
            && tap_text '^ *(App battery usage|Battery|Battery usage|Battery saver|Power consumption|電池|耗電)' ;;
    autostart)
        case "$MAKER" in
            xiaomi|redmi|poco) try_components \
                com.miui.securitycenter/com.miui.permcenter.autostart.AutoStartManagementActivity ;;
            oppo|oneplus|realme) try_components \
                com.oplus.safecenter/com.oplus.safecenter.startupapp.StartupAppListActivity \
                com.coloros.safecenter/com.coloros.safecenter.startupapp.StartupAppListActivity \
                com.coloros.safecenter/com.coloros.safecenter.permission.startup.StartupAppListActivity \
                com.oneplus.security/com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity ;;
            vivo) try_components \
                com.vivo.permissionmanager/com.vivo.permissionmanager.activity.BgStartUpManagerActivity \
                com.iqoo.secure/com.iqoo.secure.ui.phoneoptimize.BgStartUpManager ;;
            *) ds_log "no auto-start screen is known for '$MAKER'"; false ;;
        esac ;;
    maker-battery)
        case "$MAKER" in
            samsung) try_components \
                com.samsung.android.lool/com.samsung.android.sm.battery.ui.BatteryActivity \
                com.samsung.android.lool/com.samsung.android.sm.ui.battery.BatteryActivity ;;
            xiaomi|redmi|poco) try_start -n com.miui.powerkeeper/com.miui.powerkeeper.ui.HiddenAppsConfigActivity \
                    --es package_name "$PKG" --es package_label "Notification Enhancer" \
                || try_components com.miui.securitycenter/com.miui.powercenter.PowerSettings ;;
            oppo|oneplus|realme) try_components \
                com.oplus.battery/com.oplus.powermanager.fuelgaue.PowerUsageModelActivity \
                com.oplus.battery/com.oplus.powermanager.fuelgaue.PowerControlActivity \
                com.coloros.oppoguardelf/com.coloros.powermanager.fuelgaue.PowerUsageModelActivity ;;
            vivo) try_components \
                com.vivo.abe/com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity \
                com.iqoo.powersaving/com.iqoo.powersaving.PowerSavingManagerActivity ;;
            google) try_start -a android.intent.action.POWER_USAGE_SUMMARY ;;
            *) ds_log "no battery manager is known for '$MAKER'"; false ;;
        esac ;;
    app-home) demo home ;;
    app-settings) demo settings ;;
    app-conversations) demo conversations ;;
    *) ds_die "unknown screen: $SCREEN (use --help)" ;;
esac || exit 2
