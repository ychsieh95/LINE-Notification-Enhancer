#!/usr/bin/env bash
# Signs the APK from `gradle :app:assembleRelease` for a GitHub release and verifies it.
# Locally it uses the key in .signing/; the release workflow passes RELEASE_KEYSTORE and RELEASE_KEYSTORE_PASSWORD.
set -euo pipefail
cd "$(dirname "$0")/.."
# SHA-256 of the GitHub signing certificate. Changing the key stops installed copies from updating.
CERTIFICATE=ef9a6c48dbeb43aae1fe6fc479e9631015becc6e4279f95dbe4bd00462530f72
KEY_ALIAS=github-release
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/${BUILD_TOOLS_VERSION:-36.1.0}"
source tools/java-env.sh
if [[ -z "${RELEASE_KEYSTORE:-}" ]]; then
    RELEASE_KEYSTORE=.signing/github-release.jks
    RELEASE_KEYSTORE_PASSWORD=$(sed -n 's/^storePassword=//p' .signing/github-release-credentials.txt)
fi
export RELEASE_KEYSTORE_PASSWORD
test -s "$RELEASE_KEYSTORE" && test -n "${RELEASE_KEYSTORE_PASSWORD:-}" || { echo "Missing the GitHub release signing key" >&2; exit 1; }

INPUT=app/build/outputs/apk/release/app-release-unsigned.apk
OUTPUT=build/outputs/github-release
test -f "$INPUT" || { echo "Missing $INPUT. Run: gradle :app:assembleRelease" >&2; exit 1; }
VERSION=$(sed -n 's/^versionName=//p' version.properties)
VERSION_CODE=$(sed -n 's/^versionCode=//p' version.properties)
NAME="notification-enhancer-for-line-$VERSION.apk"
rm -rf "$OUTPUT"
mkdir -p "$OUTPUT"
"$BT/zipalign" -P 16 -f 4 "$INPUT" "$OUTPUT/$NAME"
"$BT/apksigner" sign --ks "$RELEASE_KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
    --ks-pass env:RELEASE_KEYSTORE_PASSWORD --v4-signing-enabled false "$OUTPUT/$NAME"

SIGNATURE=$("$BT/apksigner" verify --print-certs "$OUTPUT/$NAME")
grep -q "certificate SHA-256 digest: $CERTIFICATE" <<< "$SIGNATURE" || { echo "Unexpected signing certificate" >&2; exit 1; }
BADGING=$("$BT/aapt2" dump badging "$OUTPUT/$NAME")
grep -q "^package: name='cc.holey.linenotificationenhancer' versionCode='$VERSION_CODE' versionName='$VERSION'" <<< "$BADGING" \
    || { echo "Unexpected application ID or version" >&2; exit 1; }
if grep -q '^application-debuggable' <<< "$BADGING"; then echo "The APK is debuggable" >&2; exit 1; fi
(cd "$OUTPUT" && sha256sum "$NAME" > "$NAME.sha256")
echo "Signed and verified $OUTPUT/$NAME"
