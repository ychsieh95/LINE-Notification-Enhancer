#!/usr/bin/env bash
# Build the device test APK after tools/build-debug.sh. Android 8+ is required to run it.
set -euo pipefail
cd "$(dirname "$0")/.."
source tools/java-env.sh
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/${BUILD_TOOLS_VERSION:-36.1.0}"
ANDROID_JAR="$SDK/platforms/${ANDROID_PLATFORM:-android-36.1}/android.jar"
python3 - <<'PY'
from pathlib import Path
import shutil
for name in ('classes', 'dex'):
    path = Path('build/intermediates/notification-test') / name
    if path.exists():
        shutil.rmtree(path)
PY
mkdir -p build/intermediates/notification-test/classes build/intermediates/notification-test/dex
cat > build/intermediates/notification-test/AndroidManifest.xml <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="cc.holey.linenotificationenhancer.test">
    <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="36" />
    <application android:label="Notification presentation tests" android:hasCode="true" />
    <instrumentation android:name="cc.holey.linenotificationenhancer.NotificationPresentationTest" android:targetPackage="cc.holey.linenotificationenhancer.debug" />
    <instrumentation android:name="cc.holey.linenotificationenhancer.LanguageSettingsTest" android:targetPackage="cc.holey.linenotificationenhancer.debug" />
    <instrumentation android:name="cc.holey.linenotificationenhancer.NavigationPresentationTest" android:targetPackage="cc.holey.linenotificationenhancer.debug" />
    <instrumentation android:name="cc.holey.linenotificationenhancer.ThemePresentationTest" android:targetPackage="cc.holey.linenotificationenhancer.debug" />
    <instrumentation android:name="cc.holey.linenotificationenhancer.AppIconFlowTest" android:targetPackage="cc.holey.linenotificationenhancer.debug" />
    <instrumentation android:name="cc.holey.linenotificationenhancer.NotificationIconTest" android:targetPackage="cc.holey.linenotificationenhancer.debug" />
    <instrumentation android:name="cc.holey.linenotificationenhancer.CallAlertTest" android:targetPackage="cc.holey.linenotificationenhancer.debug" />
</manifest>
XML
"$BT/aapt2" link -o build/intermediates/notification-test/resources.apk -I "$ANDROID_JAR" \
    --manifest build/intermediates/notification-test/AndroidManifest.xml
"${JAVA_BIN}javac" --release 17 -classpath "$ANDROID_JAR:build/intermediates/app/classes" \
    -d build/intermediates/notification-test/classes tests/NotificationPresentationTest.java tests/LanguageSettingsTest.java tests/NavigationPresentationTest.java tests/ThemePresentationTest.java tests/AppIconFlowTest.java tests/NotificationIconTest.java tests/CallAlertTest.java tests/SystemDialogs.java
"${JAVA_BIN}jar" --create --file build/intermediates/notification-test/classes.jar -C build/intermediates/notification-test/classes .
"$BT/d8" --lib "$ANDROID_JAR" --classpath build/intermediates/app/classes.jar --min-api 26 \
    --output build/intermediates/notification-test/dex build/intermediates/notification-test/classes.jar
python3 - <<'PY'
from pathlib import Path
import zipfile
with zipfile.ZipFile('build/intermediates/notification-test/resources.apk') as src, zipfile.ZipFile('build/intermediates/notification-test/unsigned.apk', 'w') as dst:
    for item in src.infolist():
        dst.writestr(item, src.read(item.filename))
    for dex in Path('build/intermediates/notification-test/dex').glob('*.dex'):
        dst.write(dex, dex.name)
PY
"$BT/zipalign" -f -p 4 build/intermediates/notification-test/unsigned.apk build/intermediates/notification-test/aligned.apk
"$BT/apksigner" sign --ks .signing/debug.jks --ks-pass pass:android --key-pass pass:android \
    --out build/outputs/notification-test.apk build/intermediates/notification-test/aligned.apk
"$BT/apksigner" verify build/outputs/notification-test.apk
echo "Built: build/outputs/notification-test.apk"
