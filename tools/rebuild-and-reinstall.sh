#!/usr/bin/env bash
# Rebuild the demo, production, or local APK, then reinstall it while preserving app data.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
MODE="demo"
MODE_SET=false
SERIAL_ARGS=()

usage() {
    echo "Usage: tools/rebuild-and-reinstall.sh [--mode demo|production|local] [-s DEVICE_SERIAL]"
}

while (( $# > 0 )); do
    case "$1" in
        --mode)
            [[ $# -ge 2 ]] || { echo "--mode needs demo, production, or local" >&2; usage >&2; exit 1; }
            MODE=$2; MODE_SET=true; shift 2 ;;
        -s)
            [[ $# -ge 2 && -n "$2" ]] || { echo "-s needs a device serial" >&2; usage >&2; exit 1; }
            SERIAL_ARGS=(-s "$2"); shift 2 ;;
        --help|-h)
            usage
            echo "demo includes the screenshot/demo entry point and installs the .debug package."
            echo "production excludes demo code and installs the normal application package."
            echo "local excludes demo code and installs the .local package with its own key, beside the Play Store app."
            exit 0 ;;
        *) echo "Unknown option: $1" >&2; usage >&2; exit 1 ;;
    esac
done

[[ "$MODE" == "demo" || "$MODE" == "production" || "$MODE" == "local" ]] || {
    echo "Invalid mode: $MODE (expected demo, production, or local)" >&2
    exit 1
}

if [[ "$MODE_SET" == false && -t 0 ]]; then
    echo "Select build mode:"
    echo "  1) Demo       (.debug package with screenshot/demo tools)"
    echo "  2) Production (normal package without demo code)"
    echo "  3) Local      (.local package without demo code, installs beside the Play Store app)"
    while true; do
        read -r -p "Build mode [1-3]: " selection || { echo >&2; exit 1; }
        case "$selection" in
            1) MODE="demo"; break ;;
            2) MODE="production"; break ;;
            3) MODE="local"; break ;;
            *) echo "Enter 1 for Demo, 2 for Production, or 3 for Local." >&2 ;;
        esac
    done
fi

echo "Rebuilding $MODE APK..."
bash "$SCRIPT_DIR/build-debug.sh" --mode "$MODE"

echo "Reinstalling $MODE APK..."
bash "$SCRIPT_DIR/install-debug.sh" --mode "$MODE" "${SERIAL_ARGS[@]}"

echo "Rebuild and reinstall complete."
