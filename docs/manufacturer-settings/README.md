# Manufacturer settings screenshots with Android Device Streaming

[繁體中文（台灣）](README.zh-TW.md)

This guide sets up Android Device Streaming and Android Partner Device Labs from the command line, without Android Studio or an Android project, and uses real remote phones from Google and partner manufacturers to capture authentic, step-by-step screenshots of the system settings that Notification Enhancer for LINE asks people to change. The scripts are in [`tools/device-streaming/`](../../tools/device-streaming/) and the captures are in [`screenshots/`](screenshots/).

Every capture comes from a real, unmodified remote device through `adb exec-out screencap`. Do not edit, composite, or recreate these screenshots, and do not replace a manufacturer screen with an emulator capture. All conversation data in the app screens is the debug build's fictional demo data.

## Official references

- [Android Device Streaming](https://developer.android.com/studio/run/android-device-streaming)
- [Android CLI: `android device remote`](https://developer.android.com/tools/agents/android-cli/commands/device_remote)
- [Android CLI download](https://developer.android.com/tools/agents/android-cli/download)
- [Firebase usage quotas and pricing: Android Device Streaming](https://firebase.google.com/docs/test-lab/usage-quotas-pricing)

## Cost and quota

Device streaming includes 30 no-cost minutes per Firebase project per month. On the Spark (no-cost) plan, reservations stop at the quota. On the Blaze plan, the same 30 minutes are free and each additional minute costs US$0.15; budget alerts do not cap usage. Partner Device Labs devices use the standard device streaming pricing unless Google states otherwise. The `line-notification-enhancer` project had billing enabled when the December 2026 captures were made, and those five sessions used about 82 minutes.

Reserved time counts from the moment a reservation starts until it is removed, whether or not the device is in use. A new reservation lasts 15 minutes; `android device remote extend ID --duration=MINUTES` adds time. Removing a reservation early returns the unused minutes. Prepare the APK and the path you want to capture before reserving, and release the device as soon as you finish.

## Requirements

| Item | Location used here | Notes |
| --- | --- | --- |
| Android SDK | `~/Android/Sdk` | Reused as is. `ANDROID_SDK_ROOT` or `ANDROID_HOME` overrides it. |
| ADB | `~/Android/Sdk/platform-tools/adb` | Need not be on `PATH`; the scripts call it by full path. |
| Android CLI | `~/.android/bin/android-cli` | Version 1.1.17123800 was used. An `android` command on `PATH` or `ANDROID_CLI` takes precedence. |
| Keyring helper | `libsecret-tools` | Lets the CLI keep its Google refresh token in the system keyring instead of a plain-text file. |
| Python 3 | system `python3` | Runs the UI driver and reads UI Automator dumps. |

## One-time setup

1. Install or update the Android CLI. If it is missing, install it for the current user only:

   ```bash
   curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash
   ```

   If it exists, update it with `~/.android/bin/android-cli update`.

2. Install the keyring helper, then sign in. The sign-in opens Google's OAuth page in the browser and waits up to 5 minutes; if no browser opens, open the printed URL yourself:

   ```bash
   sudo apt install libsecret-tools
   ~/.android/bin/android-cli auth login
   ~/.android/bin/android-cli auth status
   ```

3. Pick a Firebase project. You need Editor or Owner on it, or the Firebase Test Lab Direct Access Admin and Service Usage Consumer roles. A new Spark project can be created at no cost in the [Firebase console](https://console.firebase.google.com/). This repository uses `line-notification-enhancer`; set `DS_PROJECT` or pass `--project` to use another.

4. In the Google Cloud console for that project, enable the [Device Streaming API](https://console.cloud.google.com/apis/library/devicestreaming.googleapis.com) (`devicestreaming.googleapis.com`) and turn on the manufacturers you need on the [Partner Device Labs](https://console.cloud.google.com/omnilab/partner-lab) page. The project currently has the Xiaomi, HONOR, and Transsion labs on; OPPO and OnePlus phones appear in the general catalog. No vivo or iQOO phone was available, so vivo is not covered.

5. Check readiness and the catalog:

   ```bash
   bash tools/device-streaming/discover.sh            # Google, Samsung, Xiaomi, OPPO, OnePlus, vivo
   bash tools/device-streaming/discover.sh --all      # every manufacturer
   ```

## Scripts

All scripts take `-h` for help. The scripts read `DS_PROJECT`, `DS_APP_ID` (default `cc.holey.linenotificationenhancer.debug`), and `DS_OUTPUT` (default `docs/manufacturer-settings/screenshots`).

| Script | Purpose |
| --- | --- |
| `discover.sh [--all] [REGEX]` | Shows project readiness, matching models as `CODENAME/API`, and active reservations. |
| `connect.sh CODENAME/API` | Reserves a device, connects it to the local adb server, waits for boot, and prints `RESERVATION=` and `SERIAL=`. If the connection fails, it releases the reservation. |
| `ui.sh -s SERIAL --locale LOCALE COMMAND...` | Drives the device for step-by-step captures. Chains `texts`, `tap REGEX`, `tapn REGEX N`, `tapxy X Y`, `scrollto REGEX`, `swipeup`, `swipedown`, `back`, `home`, `start ARGS... ;`, `wait S`, and `shot FLOW/NN-NAME` in one call. |
| `release.sh RESERVATION...` or `release.sh --all` | Disconnects and removes reservations, then lists what is still active. |
| `open-screen.sh -s SERIAL SCREEN` | Opens one named settings screen directly by intent or component. Exits 2 when the device has no such screen. |
| `capture.sh -s SERIAL SCREEN` | Saves one screen as `SCREEN.png` and `SCREEN.xml` in the device directory. |
| `session.sh CODENAME/API` | A quick, unattended survey: reserve, verify adb and UI Automator, install the APK, open and capture each screen from `open-screen.sh` once, list manufacturer settings activities, and release. It does not capture intermediate steps. |

## Capture a device step by step

Build the demo APK first so no reserved time is spent building:

```bash
bash tools/build-debug.sh --mode demo
```

Then, for each device:

1. Reserve and connect, and keep both values: `eval "$(bash tools/device-streaming/connect.sh a16x/36)"`.
2. Check the system language with `adb -s "$SERIAL" shell settings get system system_locales`. If it is not English (US), change it in the phone's Settings (`ui.sh ... start -a android.settings.LOCALE_SETTINGS \;` opens the language page). The shell user cannot set the system language directly; `cmd locale` only sets per-app languages.
3. Install the app without `-g`, so Android shows its real notification permission prompt: `adb -s "$SERIAL" install build/outputs/line-notification-enhancer-debug.apk`.
4. Follow the path a person takes, starting from the app, and save each screen. Use `texts` to see what is on screen, then chain the next taps and shots:

   ```bash
   U="bash tools/device-streaming/ui.sh -s $SERIAL --locale en-US"
   $U start -n cc.holey.linenotificationenhancer.debug/cc.holey.linenotificationenhancer.LauncherActivity \; \
      shot 00-app/01-conversations tap 'Finish setup.*' shot 00-app/02-permissions \
      tap 'Open settings' wait 1 shot 01-notification-access/01-app-dialog texts
   ```

5. Change the system language to 繁體中文（台灣） in Settings, then uninstall and reinstall the app so every permission starts again from the beginning, and repeat the same flows with `--locale zh-TW` and the Chinese labels. Do not replay English tap coordinates: wrapped labels move rows and buttons.
6. Release the device: `bash tools/device-streaming/release.sh "$RESERVATION"`. After any interrupted run, check with `bash tools/device-streaming/release.sh --all`.

The scripts select the remote device by the serial that the reservation adds, so other phones or emulators connected to adb are left alone. With app builds before 1.2.2, if a tap on a bottom-sheet button does nothing, tap its upper half with `tapxy`; see [Findings](#findings-for-the-app).

## Output layout

```text
docs/manufacturer-settings/screenshots/
  MANUFACTURER/MODEL/android-RELEASE-api-SDK/
    en-US/ and zh-TW/
      FLOW/NN-STEP.png      unedited device capture, in the order a person sees it
      FLOW/NN-STEP.xml      UI Automator hierarchy for the same screen
      index.tsv             file, foreground activity, build fingerprint, capture time (UTC)
      actions.log           taps, swipes, and shots, with coordinates, as a record of the path
```

Both locales of one device always have the same file list. Flow folders are numbered the same way on every device, and a flow is omitted where the device has no such setting:

| Flow | Content |
| --- | --- |
| `00-app` | Conversations before setup, the Permissions page, and Conversations after setup |
| `01-notification-access` | Permissions → Notification access → app dialog → system list → app → confirmation → back in the app |
| `02-notifications` | The Android notification permission prompt and the result |
| `03-battery-optimization` | Permissions → Battery optimization → app dialog → system request (or the maker's replacement page) → result |
| `04-…` maker flow | Samsung Never auto sleeping apps, Xiaomi Background autostart and Battery saver, or OPPO and OnePlus background activity |
| `04-suggested` to `07-…` | Suggested items: Keep app active (App info), Background usage (App info → Battery), and, on Pixel, Manufacturer battery settings (Battery Saver) |
| `08-app-ui` | Conversations, Control center, and Notifications settings from the demo scenarios |
| `website-light` | The HoleyCC Setup guide steps for this device, in the app's light appearance with the green accent, named after the guide's screenshot files (for example `03-access-list.png`). The guide uses 720-pixel-wide WebP copies. |

The device root directories of Pixel 9, Galaxy S25 (`sm-s931n`, Korean system language), and Xiaomi 14 (`23127pn0cg`) also keep earlier single-screen captures made with `session.sh`.

## Devices

| Manufacturer | Model | Catalog ID | Android | Manufacturer OS and build | Folder | Session |
| --- | --- | --- | --- | --- | --- | --- |
| Google | Pixel 9 | `tokay/36` | 16 (API 36) | Stock Android, CP1A.260505.005 | [`google/pixel-9/android-16-api-36`](screenshots/google/pixel-9/android-16-api-36/) | 19 min |
| Samsung | Galaxy A16 5G (SM-S166V) | `a16x/36` | 16 (API 36) | One UI 8.0, S166VUDS3CYJ1 | [`samsung/sm-s166v/android-16-api-36`](screenshots/samsung/sm-s166v/android-16-api-36/) | 20 min |
| Xiaomi / Redmi | Redmi Note 13 Pro 5G (2312DRA50G) | `xiaomi_lab_garnet/34` | 14 (API 34) | HyperOS 1.0.12.2.UNRMIXM | [`xiaomi/2312dra50g/android-14-api-34`](screenshots/xiaomi/2312dra50g/android-14-api-34/) | 19 min |
| OPPO | A79 5G (CPH2557) | `OP573DL1/34` | 14 (API 34) | ColorOS 14.0, CPH2557_14.0.0.1101(EX01) | [`oppo/cph2557/android-14-api-34`](screenshots/oppo/cph2557/android-14-api-34/) | 15 min |
| OnePlus | Nord CE 2 Lite 5G (CPH2381) | `OP535DL1/34` | 14 (API 34) | OxygenOS 14.0, CPH2381_14.0.0.2000(EX01) | [`oneplus/cph2381/android-14-api-34`](screenshots/oneplus/cph2381/android-14-api-34/) | 9 min |
| vivo | Not available | none | none | Funtouch OS | none | none |

## Verified navigation paths

The paths below were followed on the devices above in December 2026. English labels are from English (US); Traditional Chinese labels are from 繁體中文（台灣）.

### Every device

- Notification access: Permissions → Notification access → Open settings → Open settings in the app dialog → the system list → Notification Enhancer for LINE → turn on access → confirm. Pixel and Xiaomi open a detail page with Allow notification access (授予通知存取權); Samsung shows the confirmation as soon as the app is tapped in the list; OPPO and OnePlus open a detail page with Allow notification access.
- Notification permission: Permissions → Notifications → Open settings shows Android's prompt Allow Notification Enhancer for LINE to send you notifications? (要允許「通知強化 for LINE」傳送通知嗎？).
- Battery optimization: Permissions → Battery optimization → Open settings → Allow in the app dialog → Android's request → Allow. Pixel, OPPO, and OnePlus show Let app always run in background? (允許應用程式隨時在背景執行？); Samsung shows Stop optimizing battery usage? (停止最佳化電池用量嗎？); Xiaomi replaces the request with its own Battery saver page (below).

### Google Pixel 9, Android 16

- Background usage: App info → App battery usage → Allow background usage → Unrestricted (應用程式資訊 → 應用程式電池用量 → 允許在背景使用 → 無限制).
- Keep app active: App info → Unused app settings → Manage app if unused (未使用的應用程式設定 → 管理未使用的應用程式). The switch was off and dimmed while the app had notification access.
- Manufacturer battery settings opens Battery Saver (省電模式).

### Samsung Galaxy A16 5G, One UI 8.0

- Never auto sleeping apps: Permissions → Review settings opens Battery → Background usage limits → Never auto sleeping apps → + (Add apps) → select Notification Enhancer for LINE → Add (電池 → 背景用量上限 → 永不自動進入休眠的應用程式 → 新增應用程式 → 新增).
- Background usage: App info → Battery → Unrestricted (應用程式資訊 → 電池 → 不受限制).
- Keep app active: App info → Manage app if unused, dimmed and off while the app had notification access.

### Xiaomi Redmi Note 13 Pro 5G, HyperOS 1.0

- Notification access adds a HyperOS warning, Danger (危險): tick I'm aware of the possible risks… (我已知曉可能存在的風險…), wait for the OK (確定) countdown, then OK. There is no Android confirmation after it.
- Battery optimization opens Battery saver → Background settings (後臺配置); choose No restrictions (無限制).
- Autostart: Settings → Apps → Permissions → Background autostart → turn on Notification Enhancer for LINE (設定 → 應用程式設定 → 授權管理 → 後台啟動管理). App info and Other permissions have no Autostart switch on this version.
- Battery saver: App info → Battery saver (省電策略) shows No restrictions.

### OPPO A79 5G, ColorOS 14.0, and OnePlus Nord CE 2 Lite 5G, OxygenOS 14.0

- Background activity: App info → Battery usage → Allow background activity → Allow (應用程式資訊 → 耗電管理 → 允許完全背景行為 → 允許). Allow foreground activity (允許喚醒前景) was already on. Background activity stayed off after the battery optimization exemption, so this step is needed.
- Auto launch: not present. Neither phone has an auto launch switch in App info, under Settings → Apps, or in Special app access, and neither has a startup manager activity.

## Findings for the app

These were observed on the devices and are reported here without changing the app:

- On phones with 3-button navigation (Samsung, Xiaomi, OPPO, OnePlus), the buttons at the bottom of the app's bottom sheets sat under the navigation bar, and a tap in the lower half of a button hit the navigation bar instead, for example Home on Samsung. The captures show this overlap. It is fixed in 1.2.2: sheets now leave room for the navigation bar. The fix was checked on the Galaxy A16, Redmi Note 13 Pro, OPPO A79, and OnePlus Nord CE 2 Lite, where a tap on the lower edge of Open settings opens the setting; the `website-light` captures show it. The Permissions page itself was not affected; its last button clears the navigation bar once the page is scrolled to the end.
- One UI 8.0 names the list Never auto sleeping apps (永不自動進入休眠的應用程式), and Background usage limits is 背景用量上限 in Traditional Chinese. The app says Never sleeping apps and 背景使用限制.
- On One UI 8.0, an app that is already exempt from battery optimization is not offered in the Never auto sleeping apps picker. The Samsung captures of that picker were made after removing the exemption with `cmd deviceidle whitelist -PACKAGE`, and App info → Battery → Unrestricted restored it afterwards; this is why the Samsung background usage flow starts from Optimized.
- On HyperOS 1.0, Autostart is not in App info, where the app's Xiaomi steps say to look; it is under Settings → Apps → Permissions → Background autostart.
- On HyperOS 1.0, returning from the Battery saver page left the Permissions page showing Battery optimization as Action required until the app was reopened.
- ColorOS 14.0 and OxygenOS 14.0 have no Allow auto launch switch, and their Traditional Chinese labels are 耗電管理 and 允許完全背景行為, while the app mentions Allow auto launch, 耗電量, and 允許背景活動.
- Android 16 labels the App info setting Manage app if unused; the app mentions Pause app activity if unused or Remove permissions if app is unused. Xiaomi still uses Pause app activity if unused.
- The debug build's package name, `cc.holey.linenotificationenhancer.debug`, appears at the bottom of Pixel App info.

## Limits

- Remote lab devices are shared test phones. Their app lists include Google test infrastructure such as `androidx.test.orchestrator`, and they are wiped after each reservation.
- The adb connection runs as the `shell` user. Root, `adb root`, and changing protected system settings are not available.
- The OPPO A79 5G region list has no Taiwan entry, so its Traditional Chinese captures use 繁體中文 with the United States region (`zh-Hant-US`). Screen text is the same; date and time formats follow the US region.
- Screens marked secure by the system or by a manufacturer can return a black image or no PNG; `ui.sh` and `capture.sh` refuse to save a non-PNG result.
- On OxygenOS 14 in Traditional Chinese, App info can show 通知管理 as 不允許 (not allowed) right after the notification permission is granted, until 通知管理 is opened once; the permission itself is granted. On Android 16, the App battery usage page can keep showing the app name in English right after the system language changes. Captures show what the phone displayed after its summary was current.
- Starting the background connection fails when the Android CLI is run with `--sdk`, so the scripts pass the SDK path through `ANDROID_HOME` instead.
