#!/usr/bin/env bash
# Reusable helpers for selecting a ready Android device or emulator.

# Print one ready device serial per line.
list_device_serials() {
    local adb=${1:?adb path is required}
    local serial state rest

    while read -r serial state rest; do
        [[ "$state" == "device" ]] && printf '%s\n' "$serial"
    done < <("$adb" devices -l)
}

# Print the selected serial. Prompts and diagnostics are written to stderr so
# callers can safely use: serial="$(select_device "$ADB")"
select_device() {
    local adb=${1:?adb path is required}
    local selection
    local -a devices=()

    mapfile -t devices < <(list_device_serials "$adb")

    if (( ${#devices[@]} == 0 )); then
        echo "No ready Android device or emulator found." >&2
        echo "Connect a device, authorize USB debugging, or start an emulator, then check: $adb devices -l" >&2
        return 1
    fi

    # Interactive installs always let the user confirm the target device.
    if [[ -t 0 ]]; then
        echo "Ready Android devices/emulators:" >&2
        for selection in "${!devices[@]}"; do
            printf '  %d) %s\n' "$((selection + 1))" "${devices[selection]}" >&2
        done

        while true; do
            read -r -p "Select a device to install on [1-${#devices[@]}]: " selection
            if [[ "$selection" =~ ^[0-9]+$ ]] &&
               (( selection >= 1 && selection <= ${#devices[@]} )); then
                printf '%s\n' "${devices[selection - 1]}"
                return 0
            fi
            echo "Enter a number from 1 to ${#devices[@]}." >&2
        done
    fi

    # Preserve convenient behavior for CI when there is only one target.
    if (( ${#devices[@]} == 1 )); then
        printf '%s\n' "${devices[0]}"
        return 0
    fi

    echo "Multiple Android devices/emulators are ready:" >&2
    printf '  %s\n' "${devices[@]}" >&2
    return 2
}
