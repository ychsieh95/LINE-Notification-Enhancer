#!/usr/bin/env bash
# Dependency-free local SDK build; standard Gradle project is also included.
set -euo pipefail
cd "$(dirname "$0")/.."
MODE="demo"
if [[ "${1:-}" == "--mode" && $# -eq 2 ]]; then MODE=$2
elif [[ $# -ne 0 ]]; then echo "Usage: bash tools/build-debug.sh [--mode demo|production|local]" >&2; exit 1
fi
[[ "$MODE" == "demo" || "$MODE" == "production" || "$MODE" == "local" ]] || {
    echo "Invalid mode: $MODE (expected demo, production, or local)" >&2; exit 1;
}
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
BUILD_TOOLS="${BUILD_TOOLS_VERSION:-36.1.0}"
PLATFORM="${ANDROID_PLATFORM:-android-36.1}"
source tools/java-env.sh
BT="$SDK/build-tools/$BUILD_TOOLS"
ANDROID_JAR="$SDK/platforms/$PLATFORM/android.jar"
for tool in aapt2 d8 zipalign apksigner; do
    test -x "$BT/$tool" || { echo "Missing Android build tool: $BT/$tool" >&2; exit 1; }
done
test -f "$ANDROID_JAR" || { echo "Missing Android platform: $ANDROID_JAR" >&2; exit 1; }
# Recreate compiler outputs so package renames cannot leave stale classes in the APK.
python3 - <<'PY'
from pathlib import Path
import shutil
for name in ('generated', 'classes', 'dex'):
    path = Path('build/intermediates/app') / name
    if path.exists():
        shutil.rmtree(path)
PY
mkdir -p build/intermediates/app/resources build/intermediates/app/generated build/intermediates/app/classes build/intermediates/app/dex build/outputs
VERSION_METADATA=$(python3 - <<'PY'
from pathlib import Path
properties = dict(line.split('=', 1) for line in Path('version.properties').read_text().splitlines()
                  if line.strip() and not line.lstrip().startswith('#'))
code = int(properties['versionCode'])
name = properties['versionName'].strip()
assert code > 0 and name, 'Invalid app version'
print(code)
print(name)
PY
)
mapfile -t VERSION_FIELDS <<< "$VERSION_METADATA"
"$BT/aapt2" compile --dir app/src/main/res -o build/intermediates/app/resources.zip
RESOURCE_INPUTS=(build/intermediates/app/resources.zip)
if [[ "$MODE" == "demo" ]]; then
    "$BT/aapt2" compile --dir app/src/debug/res -o build/intermediates/app/debug-resources.zip
    RESOURCE_INPUTS+=(build/intermediates/app/debug-resources.zip)
elif [[ "$MODE" == "local" ]]; then
    LOCAL_RES=build/intermediates/app/local-res
    rm -rf "$LOCAL_RES"
    mkdir -p "$LOCAL_RES/values" "$LOCAL_RES/values-zh-rTW"
    cat > "$LOCAL_RES/values/strings.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="local_app_name">Notification Enhancer (Local)</string>
    <string name="local_service_name">Notification Enhancer (Local) · LINE notifications only</string>
</resources>
XML
    cat > "$LOCAL_RES/values-zh-rTW/strings.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="local_app_name">通知強化（本機）</string>
    <string name="local_service_name">通知強化（本機）· 僅處理 LINE 通知</string>
</resources>
XML
    "$BT/aapt2" compile --dir "$LOCAL_RES" -o build/intermediates/app/local-resources.zip
    RESOURCE_INPUTS+=(build/intermediates/app/local-resources.zip)
fi
# aapt2's standalone linker needs the manifest package, normally injected by AGP.
BUILD_MODE="$MODE" python3 - <<'PY'
import os
from pathlib import Path
manifest = Path('app/src/main/AndroidManifest.xml').read_text()
mode = os.environ['BUILD_MODE']
package = {'demo': 'cc.holey.linenotificationenhancer.debug', 'local': 'cc.holey.linenotificationenhancer.local'}.get(mode, 'cc.holey.linenotificationenhancer')
manifest = manifest.replace('<manifest ', f'<manifest package="{package}" ', 1)
manifest = manifest.replace('android:name=".', 'android:name="cc.holey.linenotificationenhancer.')
manifest = manifest.replace('android:targetActivity=".', 'android:targetActivity="cc.holey.linenotificationenhancer.')
manifest = manifest.replace('${applicationId}', package)
debug_activity = '''        <activity android:name="cc.holey.linenotificationenhancer.ScreenshotDemoActivity" android:exported="true" android:taskAffinity="cc.holey.linenotificationenhancer.demo" android:excludeFromRecents="true" android:noHistory="true">
            <intent-filter><action android:name="cc.holey.linenotificationenhancer.SCREENSHOT"/><category android:name="android.intent.category.DEFAULT"/></intent-filter>
        </activity>
        <activity-alias android:name="cc.holey.linenotificationenhancer.DemoLauncher" android:targetActivity="cc.holey.linenotificationenhancer.ScreenshotDemoActivity" android:exported="true" android:icon="@mipmap/app_icon_1_orange" android:label="@string/demo_launcher_label">
            <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
        </activity-alias>\n'''
if mode == 'demo':
    manifest = manifest.replace('    </application>', debug_activity + '    </application>')
# Local builds get their own launcher and system labels so they are not confused with the Play Store app.
if mode == 'local':
    manifest = manifest.replace('android:label="@string/app_name"', 'android:label="@string/local_app_name"')
    manifest = manifest.replace('android:label="@string/service_name"', 'android:label="@string/local_service_name"')
Path('build/intermediates/app/AndroidManifest.xml').write_text(manifest)
PY
"$BT/aapt2" link -o build/intermediates/app/resources.apk -I "$ANDROID_JAR" --manifest build/intermediates/app/AndroidManifest.xml \
    --java build/intermediates/app/generated --custom-package cc.holey.linenotificationenhancer \
    --min-sdk-version 26 --target-sdk-version 36 \
    --version-code "${VERSION_FIELDS[0]}" --version-name "${VERSION_FIELDS[1]}" "${RESOURCE_INPUTS[@]}"
# This build has no Google Play Billing Library, so Support development uses the standalone version of
# ContributionBilling, which reports contributions as unavailable; Gradle builds use the Google Play version.
source_dirs=(app/src/main/java app/src/standalone/java build/intermediates/app/generated)
[[ "$MODE" == "demo" ]] && source_dirs+=(app/src/debug/java)
find "${source_dirs[@]}" -name '*.java' ! -path 'app/src/main/java/cc/holey/linenotificationenhancer/ContributionBilling.java' \
    -print > build/intermediates/app/sources.txt
"${JAVA_BIN}javac" --release 17 -classpath "$ANDROID_JAR" -d build/intermediates/app/classes @build/intermediates/app/sources.txt
"${JAVA_BIN}jar" --create --file build/intermediates/app/classes.jar -C build/intermediates/app/classes .
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output build/intermediates/app/dex build/intermediates/app/classes.jar
python3 - <<'PY'
from pathlib import Path
import zipfile
with zipfile.ZipFile('build/intermediates/app/resources.apk') as src, zipfile.ZipFile('build/intermediates/app/unsigned.apk', 'w') as dst:
    for item in src.infolist():
        dst.writestr(item, src.read(item.filename))
    for dex in Path('build/intermediates/app/dex').glob('*.dex'):
        dst.write(dex, dex.name)
    for name in ('README.en-US.md', 'README.zh-TW.md'):
        dst.write(Path('docs/update-history/app') / name, 'assets/' + name)
PY
"$BT/zipalign" -f -p 4 build/intermediates/app/unsigned.apk build/intermediates/app/aligned.apk
mkdir -p -m 700 .signing
if [[ ! -f .signing/debug.jks ]]; then
    "${JAVA_BIN}keytool" -genkeypair -keystore .signing/debug.jks -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi
# Local builds use their own key and package so they install beside the Play Store app.
SIGNING_KEYSTORE=.signing/debug.jks
if [[ "$MODE" == "local" && ! -f .signing/local.jks ]]; then
    "${JAVA_BIN}keytool" -genkeypair -keystore .signing/local.jks -storepass android -keypass android \
        -alias localkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Local Build,O=Android,C=US"
fi
[[ "$MODE" == "local" ]] && SIGNING_KEYSTORE=.signing/local.jks
if [[ "$MODE" == "demo" ]]; then
    OUTPUT="build/outputs/line-notification-enhancer-debug.apk"
elif [[ "$MODE" == "local" ]]; then
    OUTPUT="build/outputs/line-notification-enhancer-local.apk"
else
    OUTPUT="build/outputs/line-notification-enhancer-production.apk"
fi
"$BT/apksigner" sign --ks "$SIGNING_KEYSTORE" --ks-pass pass:android --key-pass pass:android \
    --out "$OUTPUT" build/intermediates/app/aligned.apk
"$BT/apksigner" verify "$OUTPUT"
echo "Built: $OUTPUT"
