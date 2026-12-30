# Emulator screenshot workflow

[English (US)](README.md) | [繁體中文（台灣）](README.zh-TW.md)

This workflow captures real emulator pixels from the existing app screens. It installs an isolated debug application, `cc.holey.linenotificationenhancer.debug`. The debug-only entry activity selects deterministic fictional data in process memory. It does not write to the normal message buffer or preferences, and the notification listener ignores incoming LINE notifications while demo mode is active. The release source set has no entry activity or controller.

The fixed fixture clock is `2026-06-15 09:41:00 Asia/Taipei` (`DemoFixtures.REFERENCE_TIME`). The default capture includes independent English (US) and Traditional Chinese (Taiwan) UI and fixture data. Edit `app/src/main/java/cc/holey/linenotificationenhancer/DemoFixtures.java` to change fictional contacts or messages, then run `bash tools/test.sh`.

This guide also covers environment setup for when screenshot capture, device instrumentation, Gradle release builds, or ShellCheck could not run because a local prerequisite was missing.

## Requirements

- Kubuntu with Bash and Python 3.
- Android Studio SDK with platform tools, emulator, Android 36.1, and build tools 36.1.0.
- A complete JDK 17 or later. The project helper locates Android Studio's JDK.
- An existing phone-profile AVD, preferably portrait at 1080 × 1920 or higher.
- KVM access when hardware acceleration is required.

Run all commands from the repository root in a normal Ubuntu/KDE host terminal. A restricted container or coding-agent sandbox can prevent ADB from opening its server socket even when the Android SDK is correctly installed.

### Verified workstation profile

These instructions are tailored to this workstation:

| Component | Version |
| --- | --- |
| Android Studio | Quail 1, 2026.1.1 Patch 2 (`AI-261.23567.138.2611.15646644`) |
| Android Studio runtime | JetBrains Runtime 21.0.10 |
| Operating system | Ubuntu 26.04.1 LTS with KDE Plasma 6.6.6 on Wayland |
| Project Android Gradle Plugin | 9.2.1 |
| Required Gradle | 9.4.1 |
| Project SDK | Android 36.1, compile SDK 36 with minor version 1 |

Quail 1 supports AGP 7.1 through 9.2, so the project's AGP 9.2.1 is supported. AGP 9.2 requires Gradle 9.4.1 and at least JDK 17. The bundled JBR 21 is suitable for this workstation and the repository's scripts accept any complete JDK 17 or later.

## 1. Configure the Android SDK and create an AVD

The screenshot tool requires an existing Android Virtual Device (AVD). It deliberately does not download a system image, create an AVD, or wipe emulator data.

In Android Studio Quail 1:

1. Press **Ctrl+Shift+A** to open **Find Action**, search for `Device Manager`, and run the matching action.
2. Select or create the device.
3. Use the device name `Pixel 7 (API 36.0)`.
4. Start the device and wait for Android to finish booting.
5. Confirm its CLI AVD name. The capture command uses `Pixel_7_API_36.0`.

Set `ANDROID_SDK_ROOT` or `ANDROID_HOME` when the SDK is not at `$HOME/Android/Sdk`, then confirm the AVD:

```bash
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"

"$ANDROID_SDK_ROOT/emulator/emulator" -list-avds
```

If hardware acceleration fails, install KVM support and add your account to the `kvm` group:

```bash
sudo apt install qemu-kvm
sudo usermod -aG kvm "$USER"
```

Log out and back in after changing group membership. Then verify access:

```bash
test -r /dev/kvm && test -w /dev/kvm && echo "KVM ready"
```

Because this desktop uses KDE Wayland, first try the emulator normally. If its window is blank, flickers, or fails before boot, close only that AVD and retry through XWayland:

```bash
QT_QPA_PLATFORM=xcb docs/store-listing/screenshots/capture.sh \
  --avd "Pixel_7_API_36.0" \
  --output docs/store-listing/screenshots \
  --locale all
```

Alternatively, edit the AVD in Device Manager and change **Emulated Performance → Graphics** from hardware/automatic to software. Use this fallback only when the default renderer fails.

## 2. Capture screenshots

Start and manage the named AVD automatically:

```bash
docs/store-listing/screenshots/capture.sh \
  --avd "Pixel_7_API_36.0" \
  --output docs/store-listing/screenshots \
  --locale all
```

To use an emulator that is already running, first list devices and then pass its exact serial:

```bash
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
ADB="$ANDROID_SDK_ROOT/platform-tools/adb"

"$ADB" devices -l

docs/store-listing/screenshots/capture.sh \
  --serial emulator-5554 \
  --no-start \
  --output docs/store-listing/screenshots \
  --locale all
```

Do not copy the example serial without checking `adb devices -l`. If `Pixel_7_API_36.0` is already running from Android Studio, the `--avd` command reuses that emulator instead of starting a second copy. If multiple copies are running, select one explicitly with `--serial`.

Use `--scenarios` with a comma-separated subset of scenario IDs to capture only some screens. An emulator that the script started shuts down at the end unless you pass `--keep-emulator`. `--timeout` sets the boot and readiness wait, 180 seconds by default. Run `docs/store-listing/screenshots/capture.sh --help` for every option.

The tool refuses physical devices, always scopes device operations with `adb -s`, restores orientation settings, validates the PNG signature and portrait dimensions, and stops only an emulator process it started.

| Scenario | Real app page | Output |
| --- | --- | --- |
| `home` | Control center: status, setup, and settings categories | `01-home.png` |
| `conversations` | Conversation list | `02-conversations.png` |
| `conversation-detail` | Conversation preview/detail | `03-conversation-detail.png` |
| `settings` | Notifications settings | `04-settings.png` |
| `themes` | Appearance: theme, accent, app icon, and language | `05-themes.png` |
| `notification-layout` | Native and aligned notification layouts | `06-notification-layout.png` |
| `app-icons` | App icon colors and previews | `07-app-icons.png` |
| `theme-technology` | Conversation list in the Technology theme, dark | `08-theme-technology.png` |
| `theme-lovebirds` | Appearance in the Lovebirds theme | `09-theme-lovebirds.png` |

`--locale all` captures independent English (US) and Traditional Chinese (Taiwan) versions, writing every filename above under both `en-US/` and `zh-TW/` in the selected output directory. Use `--locale en-US` or `--locale zh-TW` to capture only one language into its locale subdirectory.

For manual checks, the debug-only `ScreenshotDemoActivity` also accepts `--es theme dark` and `--es color blue`, `yellow`, or `gray` to show the fictional data in the dark theme or another accent color. `capture.sh` uses the Classic theme, light, with the default green accent, except for `theme-technology` and `theme-lovebirds`, which provide the two phones in the Play Store themes panel. `--es scenario support-thanks` opens Support development and plays the lovebirds’ thank-you as if a contribution had just completed, without a purchase; it is for manual checks and is not captured. `--es scenario support-tiers` opens Support development with fictional prices for the four contribution amounts in builds from the build script; it is also only for manual checks.

There is no `notifications` capture. The app implements enhanced Android system notifications, but it has no in-app notification page; inventing one would misrepresent the product.

The script uses the repository's dependency-free `tools/build-debug.sh` because this repository intentionally has no Gradle wrapper. Android Studio/Gradle still recognizes the standard project, and its debug build uses the same `src/debug` entry point and `.debug` application ID suffix.

## 3. Start ADB and run device instrumentation tests

ADB must run outside a restricted sandbox. Start an emulator and initialize the server:

```bash
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
ADB="$ANDROID_SDK_ROOT/platform-tools/adb"

"$ADB" start-server
"$ADB" devices -l
```

Set `SERIAL` to the actual emulator serial shown by ADB:

```bash
SERIAL="emulator-5554"

"$ADB" -s "$SERIAL" shell getprop ro.kernel.qemu
"$ADB" -s "$SERIAL" shell getprop sys.boot_completed
```

Both properties must report `1`. Build and install the debug app and test APK:

```bash
bash tools/build-debug.sh
bash tools/build-notification-test.sh

"$ADB" -s "$SERIAL" install -r \
  build/outputs/line-notification-enhancer-debug.apk

"$ADB" -s "$SERIAL" install -r \
  build/outputs/notification-test.apk
```

On Android 13 or later, grant the normal notification runtime permission to the isolated debug app:

```bash
"$ADB" -s "$SERIAL" shell pm grant \
  cc.holey.linenotificationenhancer.debug \
  android.permission.POST_NOTIFICATIONS
```

Run all instrumentation suites:

```bash
for TEST in \
  NotificationPresentationTest \
  NavigationPresentationTest \
  ThemePresentationTest \
  AppIconFlowTest \
  NotificationIconTest
do
  "$ADB" -s "$SERIAL" shell am instrument -w \
    "cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.$TEST"
done
```

Each suite must finish with `OK` and a `PASS` result. These commands do not grant notification-listener access or bypass Android security controls.

### ADB troubleshooting

If ADB cannot open port 5037 in a normal terminal, clear custom socket settings and restart it:

```bash
unset ADB_SERVER_SOCKET ANDROID_ADB_SERVER_PORT
"$ADB" kill-server
ss -ltnp | grep ':5037' || true
"$ADB" start-server
```

An `Operation not permitted` error that occurs only inside a container or coding-agent sandbox must be resolved by running ADB from the host terminal. Do not run ADB as root and do not use a global `adb kill-server` from the screenshot automation script.

## 4. Install Gradle 9.4.1 and create the wrapper

Android Studio Quail's own runtime is JBR 21.0.10, while AGP 9.2 requires JDK 17 or later and Gradle 9.4.1. Configure the IDE to use its bundled runtime for this existing project:

1. Open **File → Settings → Build, Execution, Deployment → Build Tools → Gradle**.
2. For **Gradle JDK** or **Daemon JVM criteria**, select `GRADLE_LOCAL_JAVA_HOME`, the bundled `jbr-21`, or the detected JetBrains Runtime 21 installation.
3. Do not change `sourceCompatibility` or `targetCompatibility`; the app source intentionally remains Java 17 compatible.

For terminal builds, locate the bundled runtime. A standard tarball installation commonly uses `/opt/android-studio/jbr`; adjust this path if Android Studio is installed elsewhere:

```bash
export JAVA_HOME="/opt/android-studio/jbr"
test -x "$JAVA_HOME/bin/javac" || {
  echo "Set JAVA_HOME to the jbr directory inside your Android Studio installation"
  exit 1
}
"$JAVA_HOME/bin/java" -version
"$JAVA_HOME/bin/javac" -version
```

The repository's `tools/java-env.sh` already searches `/opt/android-studio/jbr`, `/usr/local/android-studio/jbr`, `$HOME/android-studio/jbr`, `JAVA_HOME`, `PATH`, and system JDK directories.

The Android Gradle Plugin in this repository requires Gradle 9.4.1. Ubuntu's distribution package can be older, so use SDKMAN or an official Gradle distribution.

Install with SDKMAN:

```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install gradle 9.4.1
gradle --version
```

Create the repository wrapper once:

```bash
gradle wrapper \
  --gradle-version 9.4.1 \
  --distribution-type bin

chmod +x gradlew
./gradlew --version
```

The wrapper files should be committed so future developers do not need a system Gradle installation. The wrapper downloads its selected Gradle distribution on its first run.

Build both variants:

```bash
./gradlew :app:assembleDebug :app:assembleRelease
```

Expected Gradle artifacts:

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release-unsigned.apk
```

The release APK can remain unsigned for compilation and source-set isolation checks. A publishing build requires a separately managed production signing key; never commit that key or its passwords.

Verify that the debug-only automation route did not enter the release manifest:

```bash
./gradlew :app:processReleaseMainManifest

mapfile -t RELEASE_MANIFESTS < <(
  find app/build/intermediates -type f -name AndroidManifest.xml -path '*release*'
)

if ((${#RELEASE_MANIFESTS[@]} == 0)); then
  echo "FAIL: no merged release manifest found"
  exit 1
elif rg -n 'ScreenshotDemoActivity|SCREENSHOT' "${RELEASE_MANIFESTS[@]}"; then
  echo "FAIL: screenshot demo route found in release"
  exit 1
else
  echo "PASS: release has no screenshot demo route"
fi
```

## 5. Install and run ShellCheck

Install ShellCheck from Ubuntu's package repository:

```bash
sudo apt update
sudo apt install shellcheck
```

Run both shell checks:

```bash
shellcheck --version
shellcheck docs/store-listing/screenshots/capture.sh
bash -n docs/store-listing/screenshots/capture.sh
```

## 6. Complete verification sequence

After the prerequisites are installed, run:

```bash
bash tools/test.sh
bash -n docs/store-listing/screenshots/capture.sh
shellcheck docs/store-listing/screenshots/capture.sh

./gradlew :app:assembleDebug :app:assembleRelease

docs/store-listing/screenshots/capture.sh \
  --avd "Pixel_7_API_36.0" \
  --output docs/store-listing/screenshots \
  --locale all

file docs/store-listing/screenshots/en-US/*.png docs/store-listing/screenshots/zh-TW/*.png
```

Also run the five instrumentation suites from section 3. Record the selected AVD name, emulator serial, test results, and screenshot dimensions in the release verification notes. Never report screenshots as generated until the PNG files exist and have been inspected.

## Safety and troubleshooting

Demo mode is optional. To browse it without ADB, tap the orange Demo Mode icon (示範模式 in Traditional Chinese) that the debug build adds to the launcher; it opens Conversations with the fictional fixtures in the device language. Tap the normal debug icon to leave demo mode and return to ordinary behavior. Mode state is process-local, so force-stopping the app also disables it. Release builds do not merge `src/debug/AndroidManifest.xml`, compile `src/debug/java`, or include `src/debug/res`, so they have no Demo Mode icon.

- **`adb` not found:** set the SDK environment variable or install Platform-Tools in SDK Manager.
- **Unauthorized/offline:** finish booting the AVD and inspect `adb devices -l`; select a `device` state emulator.
- **Multiple devices:** pass `--serial`; the script never selects a phone and never uses an unscoped device command.
- **AVD already running:** `--avd` reuses the single running emulator whose AVD name matches. If more than one instance matches, pass `--serial` explicitly.
- **Missing AVD:** use Device Manager and pass its exact name with `--avd`.
- **Startup timeout:** increase `--timeout`, check KVM permissions and free storage, then inspect `/tmp/line-enhancer-emulator-emulator-PORT.log`.
- **Localization mismatch:** use only documented `all`, `zh-TW`, or `en-US`; localization is applied inside the isolated demo process without changing user preferences.
- **Screenshot validation failure:** confirm the emulator is in portrait orientation and has adequate storage. No resize or crop is performed.

All records are fictional and local. Do not replace them with personal contacts, notification dumps, tokens, phone numbers, or real conversations. Captures must describe only functionality that the app implements. Framing, captions, or Play Store marketing artwork belongs in a separate, truthfully labeled processing step.

## Official references

- [Android Studio releases and AGP compatibility](https://developer.android.com/studio/releases/)
- [Android Studio Quail 1 Patch 2 fixed issues](https://developer.android.com/studio/releases/fixed-bugs/studio/2026.1.1)
- [Create and manage virtual devices](https://developer.android.com/studio/run/managing-avds)
- [AGP 9.2 compatibility](https://developer.android.com/build/releases/agp-9-2-0-release-notes)
- [Configure Java versions in Android builds](https://developer.android.com/build/jdks)
