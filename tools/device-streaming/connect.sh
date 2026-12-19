#!/usr/bin/env bash
# Reserves a remote device, connects it to the local adb server, and waits until it is usable.
# Usage: bash tools/device-streaming/connect.sh [--project ID] CODENAME/API
# Prints two lines on stdout for scripting:  RESERVATION=<id>  then  SERIAL=<adb serial>
# Release the device with release.sh as soon as you are done; reserved time counts against the quota.
set -euo pipefail
source "$(dirname "$0")/common.sh"

MODEL=""
while (( $# > 0 )); do
    case "$1" in
        --project) DS_PROJECT=$2; shift 2 ;;
        -h|--help) sed -n '2,5p' "$0"; exit 0 ;;
        *) MODEL=$1; shift ;;
    esac
done
[[ "$MODEL" == */* ]] || ds_die "give a CODENAME/API from discover.sh, e.g. tokay/36"
ds_require

serials() { "$DS_ADB" devices | awk 'NR > 1 && $1 != "" { print $1 }' | LC_ALL=C sort; }
before_ids="$(ds_remote list --short 2>/dev/null | LC_ALL=C sort || true)"
before_serials="$(serials)"

ds_log "Reserving $MODEL in project $DS_PROJECT"
create_ok=true
ds_remote create "$MODEL" --connect=true >&2 || create_ok=false

reservation="$(LC_ALL=C comm -13 <(printf '%s\n' "$before_ids") <(ds_remote list --short | LC_ALL=C sort) | head -1)"
[[ -n "$reservation" ]] || ds_die "no new reservation appeared; check 'android device remote list'"
# Report the ID at once so a caller can release it even if the rest fails.
printf 'RESERVATION=%s\n' "$reservation"
if [[ "$create_ok" == false ]]; then
    ds_log "Connection did not start; retrying once with verbose output"
    ds_cli -v device remote --project="$DS_PROJECT" connect "$reservation" >&2 || {
        bash "$(dirname "$0")/release.sh" --project "$DS_PROJECT" "$reservation" || true
        ds_die "could not connect to $reservation; it has been released"
    }
fi

DS_SERIAL=""
log="$HOME/.android/cli/remote-devices/daemon-connect-projects_${DS_PROJECT}_deviceSessions_session-${reservation}.log"
for i in $(seq 1 60); do
    DS_SERIAL="$(LC_ALL=C comm -13 <(printf '%s\n' "$before_serials") <(serials) | head -1)"
    [[ -n "$DS_SERIAL" ]] && break
    # Fallback: the daemon log names the local port; attach it to adb ourselves.
    port="$(grep -oE 'connected on port [0-9]+' "$log" 2>/dev/null | tail -1 | grep -oE '[0-9]+$' || true)"
    if [[ -n "$port" && $(( i % 5 )) == 0 ]]; then "$DS_ADB" connect "127.0.0.1:$port" >&2 || true; fi
    sleep 2
done
if [[ -z "$DS_SERIAL" ]]; then
    ds_log "Device did not appear in adb; releasing $reservation"
    bash "$(dirname "$0")/release.sh" --project "$DS_PROJECT" "$reservation" || true
    ds_die "connection failed"
fi
ds_adb wait-for-device
for _ in $(seq 1 60); do
    [[ "$(ds_prop sys.boot_completed)" == 1 ]] && break
    sleep 2
done
ds_log "Connected: $(ds_prop ro.product.manufacturer) $(ds_prop ro.product.model), Android $(ds_prop ro.build.version.release) (API $(ds_prop ro.build.version.sdk))"
printf 'SERIAL=%s\n' "$DS_SERIAL"
