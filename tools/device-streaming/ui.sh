#!/usr/bin/env bash
# Chains taps, scrolls, and named screenshots on a connected device for step-by-step guide captures.
# Shots go to OUTPUT/manufacturer/model/android-VERSION-api-N/LOCALE/FLOW/NN-NAME.png (+ .xml, index.tsv),
# and every action is logged to LOCALE/actions.log as a record of the path.
# Usage: bash tools/device-streaming/ui.sh -s SERIAL [--locale en-US|zh-TW] COMMAND...
#        bash tools/device-streaming/ui.sh -h   for the command list
set -euo pipefail
source "$(dirname "$0")/common.sh"

DS_SERIAL="${DS_SERIAL:-}"
DS_LOCALE="${DS_LOCALE:-en-US}"
while (( $# > 0 )); do
    case "$1" in
        -s) DS_SERIAL=$2; shift 2 ;;
        --locale) DS_LOCALE=$2; shift 2 ;;
        --output) DS_OUTPUT=$2; shift 2 ;;
        -h|--help) python3 -I -c 'import sys; print(open(sys.argv[1]).read().split("\"\"\"")[1])' "$(dirname "$0")/ui.py"; exit 0 ;;
        *) break ;;
    esac
done
[[ -n "$DS_SERIAL" && $# -gt 0 ]] || ds_die "usage: ui.sh -s SERIAL [--locale LOCALE] COMMAND..."
[[ -n "$DS_ADB" && -x "$DS_ADB" ]] || ds_die "adb not found; install SDK Platform-Tools or set ANDROID_SDK_ROOT"
DS_ADB="$DS_ADB" DS_SERIAL="$DS_SERIAL" DS_OUTPUT="$DS_OUTPUT" DS_LOCALE="$DS_LOCALE" \
    exec python3 -I "$(dirname "$0")/ui.py" "$@"
