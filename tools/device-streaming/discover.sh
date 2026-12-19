#!/usr/bin/env bash
# Lists remote device models, optionally filtered by manufacturer, and the project's readiness.
# Usage: bash tools/device-streaming/discover.sh [--project ID] [--all] [MANUFACTURER_REGEX]
# Examples: discover.sh                 # the manufacturers this project documents
#           discover.sh --all           # every manufacturer in the catalog
#           discover.sh 'samsung|xiaomi'
set -euo pipefail
source "$(dirname "$0")/common.sh"

FILTER='Google|Samsung|Xiaomi|Redmi|POCO|OPPO|OnePlus|vivo|iQOO'
while (( $# > 0 )); do
    case "$1" in
        --project) DS_PROJECT=$2; shift 2 ;;
        --all) FILTER='.'; shift ;;
        -h|--help) sed -n '2,6p' "$0"; exit 0 ;;
        *) FILTER=$1; shift ;;
    esac
done
ds_require

ds_log "Project readiness"
ds_cli device remote projects --all | sed -n '1,/^$/p'
ds_log "Models matching /$FILTER/ (CODENAME/API is what connect.sh takes)"
ds_remote models | awk -v re="$FILTER" '
    BEGIN { IGNORECASE = 1 }
    /^[├└]─/ { keep = ($0 ~ re); if (keep) print; next }
    /^[│ ] *[├└]─/ { if (keep) print; next }
    NR <= 2 { print }'
ds_log "Active reservations"
ds_remote list
