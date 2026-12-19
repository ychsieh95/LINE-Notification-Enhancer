#!/usr/bin/env bash
# Disconnects and removes remote device reservations so they stop using quota.
# Usage: bash tools/device-streaming/release.sh [--project ID] RESERVATION_ID...
#        bash tools/device-streaming/release.sh [--project ID] --all   # every active reservation
set -euo pipefail
source "$(dirname "$0")/common.sh"

ids=()
all=false
while (( $# > 0 )); do
    case "$1" in
        --project) DS_PROJECT=$2; shift 2 ;;
        --all) all=true; shift ;;
        -h|--help) sed -n '2,4p' "$0"; exit 0 ;;
        *) ids+=("$1"); shift ;;
    esac
done
ds_require
if [[ "$all" == true ]]; then
    mapfile -t ids < <(ds_remote list --short)
fi
(( ${#ids[@]} > 0 )) || { ds_log "Nothing to release"; exit 0; }

status=0
for id in "${ids[@]}"; do
    ds_log "Releasing $id"
    ds_remote disconnect "$id" >&2 || true
    ds_remote remove "$id" >&2 || status=1
done
ds_log "Still active:"
ds_remote list >&2 || true
exit "$status"
