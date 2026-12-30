# Notification Enhancer for LINE

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/oreo) [![License: AGPL v3](https://img.shields.io/badge/License-AGPL_v3-blue.svg)](LICENSE) [![Google Play](https://img.shields.io/badge/Google_Play-Notification_Enhancer_for_LINE-414141?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=cc.holey.linenotificationenhancer)

[English](README.md) | [繁體中文（台灣）](README.zh-TW.md)

Notification Enhancer for LINE turns incoming LINE notifications into a private, on-device conversation inbox. It keeps notification previews organized by chat, gives each conversation its own notification behavior, and lets you read recent preview text without opening LINE or marking a message as read.

Everything happens locally. The app has no ads or analytics. It goes online only if you turn on the optional **Sticker images** setting, to download sticker images from LINE’s sticker server, or, starting in version 1.2.2, when you send a message from **Report or suggest**. Starting in version 1.2.2, the optional **Support development** contribution uses Google Play, through the Google Play Billing Library, the app’s only third-party runtime library. It supports Android 8.0 and later and is not affiliated with LINE.

<a href="https://play.google.com/store/apps/details?id=cc.holey.linenotificationenhancer"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80"></a>

> **Why the repository has a different name:** The app was first published as LINE Notification Enhancer, the name this repository and the `cc.holey.linenotificationenhancer` package still use. Google Play flagged that name under its Impersonation policy because it starts with the LINE trademark, so the app is now called Notification Enhancer for LINE (「通知強化 for LINE」 in Traditional Chinese). The repository and package names stay unchanged so existing installs, links, and backups keep working.

## Highlights

- **A conversation inbox for notification previews:** Browse captured text by chat without opening LINE.
- **Per-chat controls:** Choose pop-up notifications, quiet notifications, mute, or no enhancement for each conversation.
- **Mute chats and still preview them:** Muting a chat in LINE stops its notifications, so nothing can be previewed. Instead, turn off pop-ups for LINE’s message notifications in Android settings and set the chat to Mute in this app: LINE’s notification is removed as it arrives, and the messages stay readable in Conversations.
- **Flexible presentation:** Switch themes, accent colors, notification layouts, conversation views, and launcher icons.
- **Local-first privacy:** Keep previews in temporary memory or private on-device storage, with configurable automatic cleanup. Starting in version 1.2.8, you can also lock the app with a PIN, a pattern, or a fingerprint or face.
- **Portable settings:** Export and import selected settings and, when you opt in, message previews.
- **No online account:** The app never uploads notification content. Its only network uses are the optional sticker image download, which is off by default, and messages you choose to send from Report or suggest. Starting in version 1.2.2, Support development asks Google Play for its prices and checkout; every feature stays free.

Browse the current [English emulator screenshots](docs/store-listing/screenshots/version-33%20(1.2.12)/app/en-US) or [Traditional Chinese emulator screenshots](docs/store-listing/screenshots/version-33%20(1.2.12)/app/zh-TW). They show the real app with fictional conversations. The [screenshot guide](docs/store-listing/screenshots/README.md) covers the capture workflow.

## How it works

Android gives the app access to posted notifications after you explicitly enable notification access. The app ignores notifications from every package except `jp.naver.line.android`, extracts the preview text LINE provides, and groups it by conversation. It can then leave the original notification alone, dismiss it, or replace it with an enhanced notification based on your global and per-chat settings.

The app cannot read messages that LINE does not include in a notification, recover older chat history, or reliably prevent an original LINE alert before Android delivers it. See [Limits](#limits) for the full set of constraints.

## Build requirements

The repository includes a Gradle project and a separate build script. The build script uses installed tools and does not need a network connection. It builds without the Google Play Billing Library, so its APKs show **Support development** as unavailable; Gradle builds include Google Play checkout. The repository does not include a Gradle wrapper.

| Tool | Requirement |
| --- | --- |
| Android platform | Android SDK 36.1 (`android-36.1`) |
| Android build tools | Version `36.1.0` for the build script |
| Java Development Kit (JDK) | Version 17 or later for the build script |
| Bash | Necessary for the shell scripts |
| Python | Python 3, necessary for the build script |
| Android platform tools | Necessary for installation with `adb` |
| Android Gradle Plugin | Version `9.2.1`, necessary for a Gradle build |
| Gradle | Version `9.4.1` or later (verified with `9.8.2`), necessary for a Gradle build |

### Build with the local SDK

1. Open a terminal in the repository directory.
2. Set the Android SDK location.

   ```bash
   export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
   ```

3. If necessary, set `JAVA_HOME` to the JDK installation directory.

   The scripts check `JAVA_HOME` first. If you do not set it, they search `PATH`, Android Studio locations, and `/usr/lib/jvm`. The scripts require a complete JDK 17 or later, including `java`, `javac`, `jar`, and `keytool`. An invalid `JAVA_HOME` stops the script with an error message.

   For Android Studio at `/opt/android-studio`, you can set the path explicitly:

   ```bash
   export JAVA_HOME="/opt/android-studio/jbr"
   ```

4. Run the message storage tests.

   ```bash
   bash tools/test.sh
   ```

5. Build the Android application package (APK).

   ```bash
   bash tools/build-debug.sh
   ```

The script writes the APK to `build/outputs/line-notification-enhancer-debug.apk`. The script creates a debug signing key at `.signing/debug.jks` if no key exists. Keep signing keys and their credentials in the `.signing/` directory, which Git ignores and which is separate from the disposable `build/` output. This key is for development builds.

The following environment variables change the script settings:

| Variable | Setting |
| --- | --- |
| `ANDROID_SDK_ROOT` | Android SDK directory. The script checks this variable first. |
| `ANDROID_HOME` | Android SDK directory when `ANDROID_SDK_ROOT` has no value. |
| `ANDROID_PLATFORM` | Platform directory name. The default is `android-36.1`. |
| `BUILD_TOOLS_VERSION` | Build tools directory name. The default is `36.1.0`. |
| `JAVA_HOME` | JDK directory. If you do not set it, the script searches for a complete JDK. |

### Build with Gradle

1. Install Gradle `9.4.1` or later (verified with `9.8.2`) and a compatible JDK.
2. Open the project in Android Studio.
3. Set the Android SDK location in Android Studio.
4. Select the installed Gradle distribution in the project settings.
5. Build the `app` module.

The first Gradle build needs a network connection to get build dependencies, including the Google Play Billing Library `9.2.1` (`com.android.billingclient:billing`) used by Support development.

### Release bundles and deobfuscation

Release builds enable R8 code shrinking, optimization, obfuscation, and resource shrinking. AGP 9 uses R8 full mode and integrated code/resource shrinking by default, and `app/proguard-rules.pro` repackages eligible classes into the default package to reduce DEX size. Manifest components retain their required names through AGP-generated keep rules. Inspect `BUNDLE-METADATA/com.android.tools/r8.json` inside the release AAB for optimization statistics: coverage is `100 - noOptimizationPercentage`, `100 - noShrinkingPercentage`, and `100 - noObfuscationPercentage`. These are R8 coverage metrics, not DEX size reduction or a security score. Use Android Studio's **Generate Signed App Bundle / APK** workflow with the release variant and your upload key for Google Play. For local build verification, run `gradle :app:bundleRelease :app:lintRelease`; the bundle is written to `app/build/outputs/bundle/release/app-release.aab` and is unsigned unless release signing is configured. The standalone `tools/build-debug.sh` script uses D8 and a development key; its production mode does not produce an optimized Play release.

R8 writes `app/build/outputs/mapping/release/mapping.txt`, and AGP embeds the matching mapping in the AAB for Play to import automatically. Archive each published AAB with its matching mapping file in the Git-ignored `releases/version-VERSION_CODE (VERSION_NAME)/` directory, which is kept outside the disposable `build/` output. A mapping from a different build cannot decode an older release. Before uploading a replacement bundle, increase `versionCode` beyond the highest value already uploaded and test the optimized release on a device.

### Current release

The production build prepared for Google Play is **1.2.12**, version code **33**, dated **2026-12-30**. `version.properties` supplies these values to both build paths. The app update history uses the same version and date.

Use the Gradle release bundle for Play Store uploads. Build and check it with `gradle :app:bundleRelease :app:lintRelease`. Sign the AAB with the existing upload key before uploading. The standalone SDK script signs development APKs with a debug key; those APKs are for local verification. Keep the signed AAB and its matching R8 `mapping.txt` together, and keep signing credentials outside version control.

### GitHub releases

When `main` on GitHub receives a `versionName` that has no GitHub release yet, the [release workflow](.github/workflows/release.yml) runs the tests, builds the APK with Gradle, signs it with the GitHub release key, and publishes it with its SHA-256 checksum under the tag `vVERSION`. The description comes from that version's entries in both app histories, or from `docs/release-notes/VERSION.md` if that file exists, followed by `docs/release-notes/install.md`. Preview it with `python3 tools/release-notes.py VERSION`. To build the same APK locally, run `gradle :app:assembleRelease` and then `bash tools/sign-release-apk.sh`, which needs the release key in `.signing/`.

### Project history

Changes to the installed app are recorded in the [English app history](docs/update-history/app/README.en-US.md) and [Traditional Chinese app history](docs/update-history/app/README.zh-TW.md). Repository, tooling, test, and documentation work is tracked separately in the [English project history](docs/update-history/project/README.en-US.md) and [Traditional Chinese project history](docs/update-history/project/README.zh-TW.md). Both build paths read the release version from `version.properties`.

Contributor rules, privacy details, and the security policy are in [CONTRIBUTING.md](docs/CONTRIBUTING.md), [PRIVACY.md](docs/PRIVACY.md), and [SECURITY.md](docs/SECURITY.md).

### Website update history

The [update history page](https://holey.cc/Tools/NotificationEnhancerForLINE/History) on holey.cc reads copies of both app history files. After a release, copy `.env.example` to `.env` and fill it in if you have not done so, then run `bash tools/sync-history.sh` to copy the files to the local HoleyCC project and the server. It shows what it will do and asks first; add `-n` to only check and compare. It needs SSH access to the server.

## Install the app

To use the app, install it from [Google Play](https://play.google.com/store/apps/details?id=cc.holey.linenotificationenhancer). You can also download a signed APK from [GitHub Releases](https://github.com/ychsieh95/LINE-Notification-Enhancer/releases). The numbered steps below install a build from this source instead.

The GitHub APK is signed with a different key than the Google Play version, so neither can update the other. To switch, export a backup under **Control center → Backup & data**, uninstall the installed version, install the other one, and import the backup. Uninstalling deletes message previews that are not in the backup. **Support development** uses Google Play checkout and may be unavailable in the GitHub version. The SHA-256 fingerprint of the GitHub signing certificate is `EF:9A:6C:48:DB:EB:43:AA:E1:FE:6F:C4:79:E9:63:10:15:BE:CC:6E:42:79:F9:5D:BE:4B:D0:04:62:53:0F:72`.

The application ID is `cc.holey.linenotificationenhancer`. Android installs it separately from older builds with the ID `com.holey.lineenhancer`. Settings and permissions from those older builds do not transfer. Disable notification access for the older app before enabling it for this build.

1. Enable USB debugging on the Android device.
2. Connect the device to the computer.
3. Accept the debugging connection on the device.
4. Install the APK.

   ```bash
   bash tools/install-debug.sh
   ```

The installation script first checks `platform-tools/adb` in the selected Android SDK directory. It then checks `PATH` if necessary. It uses `ANDROID_SDK_ROOT`, then `ANDROID_HOME`, then `$HOME/Android/Sdk` to select the SDK directory.

To check the installation tools without connecting to a device, run:

```bash
bash tools/install-debug.sh --check
```

In an interactive terminal, the script lists the ready devices and asks which one to use. You can also select the device explicitly by its serial number:

```bash
bash tools/install-debug.sh -s DEVICE_SERIAL
```

To install the current source on a phone that already has the Play Store app, build the local mode. It leaves out the demo tools, uses the application ID `cc.holey.linenotificationenhancer.local`, and is signed with a separate key at `.signing/local.jks`, so Android installs it beside the Play Store app without replacing it or its data. Its launcher icon and notification access entry are named **Notification Enhancer (Local)** so you can tell the two apart; the text inside the app is unchanged. Turn on notification access for only one of the two apps to avoid duplicate notifications:

```bash
bash tools/rebuild-and-reinstall.sh --mode local -s DEVICE_SERIAL
```

If you want to use `adb` directly, add the platform tools directory to the current terminal's `PATH`:

```bash
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
export PATH="$ANDROID_SDK_ROOT/platform-tools:$PATH"
adb install -r build/outputs/line-notification-enhancer-debug.apk
```

Repeat the path setup in each new terminal, or add the export commands to your shell configuration file. If the SDK has no `platform-tools/adb`, install **Android SDK Platform-Tools** with Android Studio's SDK Manager.

## Set up the app

1. Open **Notification Enhancer for LINE**.
2. Select **Notification access needed** on **Conversations** (**Finish setup** once access is allowed, and before version 1.2.5), or open **Control center → Permissions**.
3. Under **Notification access**, select **Open settings**, read the explanation, and enable access for this app.
4. Return to the checklist. The **Allowed** label indicates that Android reports access is allowed.
5. Under **Enhanced notifications**, select **Open settings** and allow this app to send notifications.
6. Under **Battery optimization**, open the instructions, then App info → Battery → **Unrestricted**.
7. Review **Background execution**, **Keep app active**, and the manufacturer settings. On Samsung, Xiaomi (including Redmi and POCO), OPPO, realme, OnePlus, vivo (including iQOO), Huawei, and Honor phones, the first suggested item gives that maker’s steps, such as **Never sleeping apps** on Samsung, so the phone does not stop the app in the background without restarting it; other phones show the general **Manufacturer battery settings** item. Settings that cannot be verified are marked **Manual review**.
8. Select **Start using** to return to **Conversations**.
9. Enable message previews in LINE.
10. Send a LINE message from a second account or device.
11. Return to **Conversations** and make sure the conversation appears.

The checklist refreshes after returning from Android settings. Its progress counts notification access, enhanced notifications, and battery optimization exemption. Manufacturer-specific limits and unused-app settings require manual review. No location or Do Not Disturb access is requested. You can revisit battery instructions through **Control center → Permissions → Battery optimization**. Device-specific labels and restrictions can differ.

Android can restrict notification access for an APK that you install outside an application store. If Android blocks access, use this procedure:

1. Open the Android **App info** page for Notification Enhancer for LINE.
2. Open the page menu.
3. Select **Allow restricted settings**, if available.
4. Repeat the notification access procedure.

Android interface labels can differ with the device and system language. The app cannot give itself notification access.

## Use the app

**Conversations** is the app's home. Its header shows whether LINE notifications are being processed: **Listening for LINE**, **Listener paused**, or **Notification access needed**. While the listener is paused, select the status to resume; when access is missing, a red **Notification access needed** card shows the setup progress and opens the Permissions page. If another required permission is missing, a **Finish setup** card shows the progress instead. Before version 1.2.5, missing access showed both a status and the **Finish setup** card. Below the header are a search field, a **Sort and view** button, filters for each notification mode, and the conversation list. Each conversation shows its LINE avatar when Android provides one, or a colored initial otherwise.

The gear on the right of the **Conversations** title opens the **Control center**. It starts with a status line showing whether LINE notifications are being processed, which becomes a colored card when processing is paused or notification access is missing, followed by **Process LINE notifications** and **Replace original notifications**, and a **Finish setup** card while a required permission is missing. Starting in version 1.2.5, while notification access is missing, the colored status card shows the setup progress and the **Finish setup** card is left out. Each category is listed with its current state, in two groups: **Notifications & conversations** (**Notifications**, **LINE calls**, and **Conversation list**) and **App settings** (**Appearance**, **Storage & privacy**, **Backup & data**, and, once setup is complete, **Permissions**), followed by App information (Features, Update history, Privacy, Report or suggest, **Support development**, and About). Support development is in App settings in versions 1.2.5 and 1.2.6, and in About before that. Starting in version 1.2.2, Report or suggest has a form for your email, subject, and message, which are required, and an optional name, with switches to include the app version (on by default) and device info: model, OS version (such as One UI 9.0), Android version, and API level (off by default); **Send message** sends it to the developer, and the website contact form and email remain available below it. Starting in version 1.2.2, About also names the app’s license, the GNU Affero General Public License v3.0, with links to the license text and the source code. Each page opened from it has a back button and a large title that turns into a compact title as you scroll. Dialogs open as sheets that reach the bottom of the screen, or as centered cards on wide screens. On screens at least 720 dp wide, such as tablets and phones in landscape, Conversations shows the list and the open conversation side by side.

### Read a message preview

1. Open the app. **Conversations** is the first page.
2. Select a conversation.
3. Read the message previews.

This procedure does not open LINE. Messages appear as chat bubbles under date labels, with only each message's time inside its bubble. While you scroll, the date of the topmost message floats at the top of the screen once its label has scrolled away. Consecutive messages from one sender form a run whose last bubble has a tail. In group chats, the first bubble of a run shows the sender's name and the last shows the sender's initial beside it. Select the search icon to find text in the conversation; matches are highlighted. The options button (**⋮**) sets the message order to **Oldest first (default)** or **Newest first**.

### Find, sort, and view conversations

Type in **Search conversations** to filter conversations by name. The filter chips below it (**All**, **Pop-up**, **No pop-up**, **Muted**, and **Off**) show how many conversations use each notification mode. Select a chip to show only those conversations; select it again or press Back to show all. Hidden conversations leave the list and its counts. While any conversation is hidden, a **Hidden conversations** row at the end of the list shows how many; **Sort and view** also always has a **Hidden conversations** link. Either opens Hidden conversations, which lists only them with its own search and no filter chips; select a conversation to read it, and press Back to return to Conversations as you left it. Hide or unhide a conversation from **Show actions**, from **Hide from Conversations** in the conversation's options, or with a swipe or long press set to **Hide or unhide**. Hiding changes only the list: the conversation's notifications are still enhanced, and backups keep which conversations are hidden. Select **Sort and view** beside the search field to choose the view type and order. The app remembers both selections.

- **Sort by:** Newest first (default), Oldest first, Name (A–Z), or Name (Z–A).
- **Compact** (default): Show the avatar, conversation name, notification-mode icon, message count, and latest time above the message preview.
- **Detailed:** Show a larger avatar and a longer message preview, with the notification mode as a labeled chip beside the message count.

In Compact view, a ringing bell means pop-up notifications, a plain bell means notifications without pop-ups, a crossed-out bell means muted, and a prohibited symbol means conversation enhancement is off. Tap a mode icon to switch that conversation between Notification with pop-up, Notification without pop-up, and Mute: the page dims, the conversation’s row lifts, and a menu opens from the bottom of the screen with the current mode checked. Tap outside the menu or press Back to close it without a change. Under **Card while changing mode** in **Control center → Conversation list**, choose what happens when the menu would cover the row: **Float the card above the menu** (default) moves only the row up, **Scroll the list, then scroll back** scrolls the list until the row is above the menu and returns it to where it was when the menu closes, and **Keep the card in place** leaves the row where it is and names the conversation in the menu. Long-press a mode icon to read its description.

The floating scroll buttons show only where they lead somewhere: the up arrow away from the top and the down arrow away from the bottom. They hide while the list scrolls and return when it stops.

**Control center → Conversation list** holds the list's appearance settings, with a live preview of fictional conversations that updates as you choose: **View type**, **Sort by**, **Notification mode icons** (each style shown as a tile with both icons), **Notification mode icon position**, **Card while changing mode**, **Date and time format**, and **Floating scroll buttons**. **View type** shows **Compact** and **Detailed** as small pictures of the list. **Card while changing mode** shows **Float**, **Scroll**, and **Stay** as short looping animations of the menu opening over the lowest card, or still pictures when Android's **Remove animations** is on. Its **Try it** row opens a page of fictional conversations that opens the real menu with the chosen motion; choices there are not saved. Once you scroll past the live preview, a copy stays pinned under the top bar so changes further down show on screen. It shows as many conversations as fit in half the screen's height, and always at least one; drag the handle along its bottom edge to choose how many it shows, up to 70% of the screen, and the page remembers your choice. Its button collapses it to one line with the current mode icons, and it moves away at **Card while changing mode**. Under **Date and time format**, choose **Smart** (default), **Time only**, **Date and time**, or **ISO style**. Smart shows only the time for today, Yesterday with the time for the previous day, and the date and time for older messages. This format applies to the conversation list; inside a conversation, each message shows only its time. The 12- or 24-hour clock follows the device setting. Under **Floating scroll buttons**, use **Show Top and Bottom buttons** to enable or disable them on both Conversations and conversation previews. The choice is saved and is enabled by default.

### Open a LINE conversation

Opening a conversation in LINE can mark its messages as read.

1. Select **Open chat in LINE** at the bottom of the conversation.
2. Select **Open in LINE** in the confirmation dialog.

You can also select an enhanced system notification to open LINE directly. If the original conversation link expires, open LINE manually.

### Change conversation controls

1. Open a conversation from **Conversations**.
2. Set **Enhance this conversation** to the necessary position. While it is off, new messages from that chat are not captured and LINE's notifications stay as they are.

Under **Notification mode**, select **Pop-up** (Notification with pop-up, the default), **No pop-up** (Notification without pop-up), or **Mute**. Mute continues until you select another mode. The no-pop-up channel is silent by default. When you select **Notification without pop-up**, the page shows a hint for LINE's original notification. Select the inline settings link to open LINE's Android notification settings. Samsung devices use the label **Notifications pop-up**. Other devices use **Show as pop-up**. Android labels can still differ by system version and manufacturer. Modes apply to enhanced notifications while conversation enhancement is enabled. Original LINE notifications follow the replacement setting in the Control center. LINE can show a pop-up or play an alert before this app receives and replaces or dismisses its notification. Android notification settings and Do Not Disturb can suppress pop-ups even when the pop-up mode is selected. New messages append to the messages in the currently active Android notification. The app preview record is not used to rebuild notification history. After a notification is dismissed, the next notification starts with only the new message. If you dismiss the notification, the next new message can create a notification and alert again.

### Change notification settings

1. Open the **Control center** with the gear on **Conversations**.
2. Set **Process LINE notifications** to the necessary position.
3. Set **Replace original notifications** to the necessary position.
4. Open **Notifications**.
5. Under **Delivery**, select **Notification sound & lock screen** to open the Android notification settings.

Enhanced notifications use the pop-up channel by default.

### Choose notification buttons

1. Open **Control center → Notifications**.
2. Under **Buttons on notifications**, set **Show Configure** to the necessary position.
3. Set **Show Open in LINE** to the necessary position.
4. To change the order of the buttons on notifications, drag a button by its handle (the two bars at the start of its row) to a new place. With a screen reader, use the handle's **Move up** or **Move down** action.

The choices apply to existing visible enhanced notifications and to new notifications. Both buttons are enabled by default. The pop-up channel has high importance and allows sound and pop-ups. The no-pop-up channel has low importance and is silent by default. Existing Android channel settings remain in effect. Android notification settings control their sound and lock screen display. Enabling replacement also processes original notifications already present. Changing a conversation mode removes its existing originals after an enhanced replacement is available. To prevent original LINE pop-ups, follow the **Suggested** note under **Replace original notifications** in the Control center while replacement is enabled, which recommends turning off **Notifications pop-up** for LINE (**Show as pop-up** on other devices). Turn off LINE pop-ups in Android settings, but keep LINE notifications enabled so this app can receive them. The note uses **Notifications pop-up** on Samsung devices and **Show as pop-up** on other devices, and its **Open settings** button opens LINE's Android notification settings. A notification listener cannot reliably prevent a pop-up before LINE posts its notification.

### Pop up LINE calls when LINE's pop-ups are off

1. Open **Control center → LINE calls**.
2. Turn on **Pop up when LINE’s pop-ups are off**. Select **How call pop-ups work** to read these details in a sheet.

Turning off pop-ups for LINE in Android settings can also stop incoming LINE calls from popping up, especially when the device applies the setting to every LINE notification category. With this setting on, the app checks how Android will show each incoming LINE call notification. If it will not pop up, the app shows its own pop-up in the **LINE incoming calls** notification category. The pop-up is silent, because LINE still plays its own ringtone and vibration for the call even with its pop-up off; a sound here would ring twice. If LINE's own call notification can still pop up, the app does nothing, so you never get two. **Answer** and **Decline** are LINE's own buttons with LINE's labels, so they do exactly what LINE does. **Ignore** removes the app's pop-up, while the call keeps ringing in LINE; swiping the pop-up away does the same. The pop-up disappears when LINE removes its call notification, such as after the call is answered, declined, or missed. The setting is off by default. If you have turned off LINE's own ringing, add a sound to the **LINE incoming calls** category of the app's Android notification settings; it then repeats until you act or the call stops ringing. Under **On the lock screen**, choose **Full-screen call screen (default)** or **Notification**. Before version 1.2.7, **Notification** is the default. With **Full-screen call screen**, a locked phone wakes to a call screen with the caller, LINE's **Answer** and **Decline**, and **Ignore**. If LINE's button opens a screen, the app asks you to unlock first. On Android 14 and later, full-screen notifications need your permission: **LINE calls** shows a **Permission needed** warning with an **Allow full-screen notifications** link to the system setting until you allow it, and until then calls appear as notifications. While the phone is unlocked, Android shows the call as a pop-up either way. The call screen shows one row of round buttons with icons and labels: a red **Decline**, a gray **Ignore**, and a green **Answer**. By default they appear in that order, matching Android; under **Button order** on **LINE calls**, choose any of the six left-to-right orders, shown as round call buttons. Starting in version 1.2.11, you can also drag a button left or right there to move it; tap to choose from the list. Starting in version 1.2.11, **Button gesture** on **LINE calls** sets how these buttons work on the full-screen call screen: **Swipe up (default)**, **Swipe to center**, or **Tap**. Before version 1.2.11, the buttons are always tapped. With either swipe, an accidental touch does nothing, and sliding back before letting go cancels. With **Swipe up**, drag a button up and let go. With **Swipe to center**, drag a button to the circle in the middle and let go once the circle lights up: **Decline** and **Answer** sit on either side of the circle, on the sides that **Button order** gives them, and **Ignore** sits below it and swipes up. The pop-up’s buttons are always tapped, and screen readers activate the buttons as usual without a swipe. The choice appears while **Full-screen call screen** is selected. The call screen and the **Notification** pop-up follow the order you choose; the app recognizes LINE's Answer and Decline from the call itself, whatever language LINE uses. With **Full-screen call screen**, the pop-up uses Android's call style, with a red **Decline**, a gray **Ignore**, and a green **Answer**; Android always keeps this pop-up's Decline on the left and Answer on the right, whatever **Button order** you choose. With **Notification**, Android shows the pop-up buttons in its usual color, because it allows colored buttons only for call-style notifications with a full-screen intent. Do Not Disturb can silence it like other app notifications. Calls are never captured as messages, replaced, or muted, even when LINE posts a call notification without a category.

### Show sticker images

1. Open **Control center → Notifications**.
2. Under **Sticker images**, turn on **Show sticker images**.
3. Read how the download works, then choose **Turn on**.

When someone sends a sticker, the enhanced notification first shows LINE’s text, then updates quietly with the sticker image once it is downloaded. Images appear in the **Native conversation** layout and in the **Custom aligned** layout’s **Bold sender names** style; the other styles keep showing text. Conversation previews in the app also show the sticker image in place of LINE’s text once it is downloaded. The setting is off by default because it is the app’s only network use. See [Privacy and data storage](#privacy-and-data-storage).

### Choose appearance and notification layouts

1. Open **Control center → Appearance**.
2. Choose **System settings (default)**, **Light**, or **Dark**. Each option shows a small phone in that theme; the default follows the system.
3. Choose **Green (default)**, **Blue**, **Yellow**, or **Gray** as the accent color. Each accent tints the whole app: pages, cards, text, and highlights, in both light and dark themes.
4. Open **Control center → Notifications** and select the **Notification layout** row, which shows the current layout.
5. Choose **Native conversation** (default) or **Custom aligned**. The selected layout is outlined and checked.
6. For Custom aligned, choose **Standard text** (default), **Message list**, or **Bold sender names**.

Starting in 1.2.12, **Control center → Appearance → App theme** adds **Technology** and **Lovebirds** alongside **Classic**, the default. Technology uses graphite and ice blue with a circuit-board background and outlined cards. Lovebirds uses cream, peach, and leaf green with rounded cards, and shows chibi illustrations of Caibi and Doubi in the picker and on the empty Conversations screen. They also fly or perch at random positions behind Conversations, chat previews, and settings, with front, side, and rear views. They sometimes land on the upper edge of an option menu or peek around a corner. When Android animations are off, the birds stay still. All three themes support System, Light, and Dark. The new theme choice stays on the device. The accent selector is available in Classic and remembers your selection when you switch themes.

Native conversation uses Android MessagingStyle on Android 9 and later, with expanded text on Android 8. Custom aligned keeps message text aligned without a sender-avatar column. Android controls the final notification appearance. Bold sender names uses a custom view that preserves bold sender headings; Standard text and Message list use Android text templates, which can show them in regular weight on some devices.

### Change the app icon

1. Open **Control center → Appearance → App icon**.
2. Under **Icon layout**, choose Three dots, `LINE` text, Message plus, Three dots sparkle, `LINE` text sparkle, Message sparkle, Notification stack, Bell inbox, or Organizer.
3. Under **Icon color base**, choose Green (default), Blue, Yellow, Orange, Brown, Gray, Black, or White. Each option previews the chosen layout in that color.

The default is the three-dots icon in Green. Each layout or color you choose is applied right away; there is no Save step, and the page stays open while the launcher refreshes. Applying updates the launcher and notification small icons. Visible notifications update quietly. The selected color is requested as the notification accent. Android controls the final tint and badges. The app accent color is a separate setting under **Appearance**, which also holds **Language**.

### Remove message previews

1. Open **Control center → Backup & data**.
2. Select **Clear all previews**.
3. Select **Clear** in the confirmation sheet.

The app removes its message previews and enhanced notifications. Saved conversation settings remain visible without message history. This procedure does not remove LINE messages.

To reset conversation controls, open **Control center → Backup & data**, select **Reset per-chat controls**, review the confirmation sheet, and select **Reset**. This restores per-chat modes, enhancement choices, muted states, and remembered settings to their defaults, and unpins pinned conversations. Starting in version 1.2.9, it also shows hidden conversations again. It does not clear captured previews or LINE chats. To delete one conversation, swipe it left in Conversations, or open it, select the options button (**⋮**), and select **Delete conversation**; then confirm. This removes its captured history, saved settings, enhanced notification, and shortcut. It does not delete LINE messages. New incoming messages can recreate the conversation with default settings. Older saved settings without a stored name appear as **Saved conversation** until another LINE notification identifies them.

In Conversations, swiping a conversation right pins or unpins it by default, swiping left deletes it, and a long press pins or unpins it. Under **Swipe and long press** in **Control center → Conversation list**, choose **Pin or unpin**, **Hide or unhide**, **Mute or unmute**, **Change notification mode**, **Turn enhancement on or off**, **Open in LINE**, **Dismiss notification**, **Clear previews**, **Delete conversation**, or **Show actions** for each swipe direction and for a long press, and **Off** for a swipe direction. Unmuting returns a conversation to the mode it had before; mute and mode changes apply only while enhancement is on. **Clear previews** keeps the conversation's settings, and **Open in LINE**, **Clear previews**, and **Delete conversation** ask first. **Undo instead of asking**, on by default, deletes from a gesture at once with **Undo** offered for a few seconds; turn it off to be asked first. Turn on **Buttons on a short swipe** to have a shorter swipe show buttons for both swipe actions and **More**. **Show actions** opens a sheet with every action, where muting can also last 1, 8, or 24 hours. Select **Try it** to try your choices on fictional conversations. Screen readers offer the long-press action, both swipe actions, and **Delete conversation** on each row.

### Support development

Starting in version 1.2.2, **Control center → Support development** (in **About** before version 1.2.5) offers an optional one-time contribution through Google Play. Every feature stays free, and contributing unlocks nothing. Starting in version 1.2.6, you can choose from four amounts: **Buy the developer a drink**, **Buy the developer a coffee**, **Buy the developer a meal**, or **Super support**. Each shows its price from Google Play in your currency, and Google Play checkout opens only when you tap one. Amounts that Google Play does not offer are left out. Versions 1.2.2 to 1.2.5 have a single **Contribute** button instead. You can contribute again later. If Google Play billing or the contribution is unavailable, the section says so and offers **Try again**. A pending payment is finished the next time you open the app after Google Play confirms it. When a contribution completes while Support development is open, the two lovebirds fly in to say thank you.

### Export and import a backup

1. Open **Control center → Backup & data**.
2. Select **Export backup** or **Import backup**.
3. Choose **All** (both settings groups), **App settings**, or **Conversation settings**.
4. Optionally turn on **Include message previews**. It is off by default for both export and import.
5. For export, review the selected data and choose where to save the `.lne` file. For import, choose a file, review the actual sections present, and confirm.

App settings include language, theme, accent color, notification layout and renderer, notification buttons and their order, duplicate-message time window, message limit, date and time format, notification mode icon style and position, card motion while changing mode, swipe and long press actions, message preview storage, the saved app icon selection, and the Control center switches. Starting in version 1.2.9, they also include the **LINE calls** settings, **Sticker images**, the sort order of conversations and of messages, and the screenshot settings. An imported icon selection is applied to the launcher and notification icons right after the import. If a backup would turn on Sticker images, which uses the network, the import confirmation explains it first. Conversation settings include names, enhancement controls, notification modes, temporary mute end times, and pinned and hidden conversations. Message previews are a separate opt-in option. Unselected settings and previews are left unchanged on import. Choosing All in a partial backup restores only the available selected sections; a file with no selected sections cannot be imported. Older v1–v20 backups remain readable with the same selection controls; settings that an older backup does not have stay unchanged.

Backups exclude Android permissions, battery mode, avatars, notification channels, LINE links, App lock, and the conversation list’s view type and scroll button setting. Starting in version 1.2.11, new backups use format v21 (v20 in versions 1.2.9 and 1.2.10) and cannot be read by earlier app versions. Files are limited to 8 MB and are not encrypted; keep them private. Import validates the complete file before changing data. Imported settings replace matching selected settings without clearing other data. When previews are included, duplicates and previews outside the configured preview auto-clear time are skipped, and normal limits apply. Imported previews follow the selected message preview storage setting and do not reconstruct system notifications.

## Privacy and data storage

The app processes notifications only from the LINE package `jp.naver.line.android`. Android notification access can give access to notifications from other apps. The app checks the source package before it reads message content.

The app keeps conversation links in process memory. Message previews are saved in the app’s private on-device files by default (**Local device storage**). Locally stored previews survive app updates, app restarts, and device restarts, but Android deletes them when you uninstall the app. In **Control center → Storage & privacy → Message preview storage**, you can select **Memory only** to keep previews in process memory, where they disappear when the app process stops. Preview auto-clear defaults to Never and can be set to 1, 3, 7, or 30 days after each message for either storage mode. Conversation avatars from LINE's notifications follow the same storage choice. An avatar is kept only while its conversation is listed and is deleted when the conversation is removed, when previews are cleared, or when you switch to **Memory only**. Turning off **Process LINE notifications** removes the app's notifications and conversation shortcuts but keeps conversations, previews, and avatars; only **Clear all previews** removes them all.

In **Control center → Storage & privacy → Message limit**, choose how many messages each conversation keeps: from 1 to 500, or **Unlimited**. The default is 100. The limit applies to all conversations, and lowering it removes older messages right away. Unlimited keeps every message until preview auto-clear removes it and shows a warning, because it can use a lot of memory and storage. The app keeps up to 50 conversations in either case. **Duplicate message filter**, under **Control center → Notifications**, treats adjacent messages from the same sender with identical text as one message when their LINE timestamps differ by no more than the selected window, from 1 to 1000 ms (default 50 ms).

Android keeps the content of enhanced system notifications separately. These notifications can remain after the app process stops. Notification auto-clear separately defaults to Never and can be set to 1, 3, 7, or 30 days after the latest message in the conversation. You can dismiss them earlier.

On Android 11 and later, Android can also cache conversation shortcut names and avatars. These shortcuts contain no message text or LINE conversation links. The app removes expired shortcuts during its periodic cleanup and removes all its conversation shortcuts when you clear previews or notification access disconnects. Android can retain this metadata while the app process is stopped.

When you select local device storage, the app writes message previews to a private file. An explicit **Export backup** action writes captured messages and settings to a separate file chosen through Android’s file picker. Backups are not encrypted and remain until you delete them; clearing previews or deleting a conversation does not delete exported files. The app does not upload messages. It has the `INTERNET` permission for two uses. Starting in version 1.2.2, when you tap **Send message** in **Report or suggest**, the app sends the email, subject, and message you entered, your name if given, and the app version and device info if you include them, over HTTPS to `holey.cc`, which forwards them to the developer through Telegram and does not save them. The other use is the optional **Sticker images** setting, which is off by default. When it is on, the app downloads each sticker’s public image over HTTPS from LINE’s sticker server (`line-scdn.net`), at the address LINE includes in its sticker notification. The request shares the device’s IP address and the sticker’s image address with LINE; message text, names, conversations, and settings are never sent. Downloaded images stay in a private cache of up to 200 images, which the app deletes when you turn the setting off or clear all previews. Saved message previews keep the sticker’s address.

Starting in version 1.2.2, **Control center → Support development** (in **About** before version 1.2.5) uses the Google Play Billing Library, the app’s only third-party runtime library, to ask the Google Play Store app on the device for the contribution amounts and prices when you open Support development, and to open Google Play checkout when you tap an amount (**Contribute** before version 1.2.6). Google Play handles the payment, so the app never sees payment details. The app receives only the purchase status and purchase token, and keeps the 20 most recent tokens in private `SharedPreferences` so that it thanks you once per contribution. The Google Play Billing Library can send Google diagnostic information about these billing requests. Message text, names, conversations, and settings are never shared with Google Play. Builds from the standalone build script do not include the library.

Starting in version 1.2.8, **Control center → Storage & privacy → App lock** can lock the app’s pages with a 6-digit PIN or a pattern of at least 4 dots. It is off by default. On Android 9 and later, **Fingerprint or face unlock** can be added, through Android’s own prompt, which tells the app only whether it succeeded; the PIN or pattern always works too. **Ask to unlock again** chooses how long you can be away before the app locks: not at all (the default), 1, 5, 15, or 30 minutes, 1 hour, or a custom time of up to 1440 minutes. The app always starts locked after its process stops. After 5 wrong attempts, each further attempt needs a wait that doubles from 30 seconds up to 15 minutes. Changing or turning off the lock asks for the PIN, pattern, fingerprint, or face again. The app stores only a salted PBKDF2 hash, the lock’s settings, and the number of recent wrong attempts, in a separate private file that backups and resets never include. A forgotten PIN or pattern cannot be recovered: use fingerprint or face unlock if it is on, or clear the app’s data in Android’s App info, which also removes its settings and previews. App lock hides the app’s pages in recent-app previews; on Android 12 and earlier, this also blocks screenshots of the app. It does not encrypt previews, and it does not lock notifications or incoming call screens.

The app saves these settings in private Android `SharedPreferences`:

- Global settings.
- Hash values that identify conversations.
- Names and types of configured conversations.
- Conversation enhancement settings.
- Conversation notification modes and any existing temporary mute end times.

Hash values identify conversations; they do not encrypt message content. The app excludes all app data from Android cloud backup and device-to-device transfer. Screenshots and recent-app previews can contain visible message text.

## Limits

- The app can read only the text that LINE includes in notifications.
- The app cannot recover hidden text, attachments without text, or earlier conversation history.
- Sticker images depend on the sticker address that LINE includes in its notification. A sticker shows as text if LINE omits the address or the download fails.
- Photos, videos, and files cannot be previewed. LINE’s notification carries only a text such as “sent a photo”; the photo, video, or file itself is stored on LINE’s server, where only the LINE app signed in to your account can open it. The app has no permission to access it, so open the chat in LINE to view it.
- The app cannot collect messages when LINE supplies no notification.
- The app identifies a conversation with LINE's notification shortcut identifier when available, otherwise with Android's source-notification key. Visible names are labels and do not merge same-titled conversations.
- If LINE changes or reuses its source notification identifiers, the app can create a separate entry or cannot distinguish those conversations.
- Notifications without structured conversation data cannot reliably identify group members.
- The app ignores summary notifications and notifications with a category other than messages.
- Android permissions, notification channels, background restrictions, and LINE notification formats can affect operation.
- The app cannot reliably stop the first sound from an original notification.
- The app cannot reliably read another app's pop-up toggle. Its Samsung/non-Samsung wording is device guidance, not detected setting state.
- The app does not identify recall status or recover text that it did not receive.
- The app does not guarantee compatibility with every LINE version or device manufacturer.

## Verification

The build script checks the APK signature. The Java tests check duplicate detection, message order, expiration, storage limits, and data removal. These checks do not need an Android emulator.

The notification regression test requires an Android 11 or later device or emulator. After building the app, build and run the test APK:

```bash
bash tools/build-notification-test.sh
"$ANDROID_SDK_ROOT/platform-tools/adb" install -r build/outputs/line-notification-enhancer-debug.apk
"$ANDROID_SDK_ROOT/platform-tools/adb" install -r build/outputs/notification-test.apk
"$ANDROID_SDK_ROOT/platform-tools/adb" shell am instrument -w cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.NotificationPresentationTest
```

This test checks the contact title, message history, sender avatar, native templates, published shortcut association, and that conversation avatars follow Message preview storage. Instrumentation restarts the app process, which clears in-memory previews. Add `-e preview true` before the test component to leave a synthetic notification for visual inspection. With it, add `-e long true` to include a fictional message cut off at LINE's 1,024-character limit, also saved to the app's previews so the conversation view can be checked, and `-e layout aligned -e style STYLE` to preview a custom layout style (`big_text`, `inbox`, or `remote_views`). Run again with `-e cleanup true` to remove the synthetic notification and its shortcut. The test does not change LINE messages.

To check the app's navigation, the quick mode menu, backups, sheets, and the permission checklist, run:

```bash
"$ANDROID_SDK_ROOT/platform-tools/adb" shell am instrument -w cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.NavigationPresentationTest
```

This check opens Conversations and every page of the Control center, and tests the quick notification mode menu under each **Card while changing mode** choice, the conversation controls and reading view, backup selection, sheet and permission button layouts, and global language changes. Add `-e preview_only true` before the test component to check only the quick mode menu and the reading view. It does not grant or revoke permissions.

To check language switching in Appearance, including fictional-message preview mode, run:

```bash
"$ANDROID_SDK_ROOT/platform-tools/adb" shell am instrument -w cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.LanguageSettingsTest
```

This check selects English, Traditional Chinese, and the system language, verifies that page recreation settles, and checks translated fake messages. It restores the saved app language after the test.

To check Light/Dark/System theme selection, page palettes, dialogs, and retained-page refresh:

```bash
"$ANDROID_SDK_ROOT/platform-tools/adb" shell am instrument -w cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.ThemePresentationTest
```

The check restores the saved app theme and does not change the phone’s system theme.

Real LINE operation needs tests on Android devices. Use Android 8 and Android 13 or later, including a current Android version.

| Check | Expected result |
| --- | --- |
| Enable and disable notification access. | The app processes LINE notifications only while access is available. |
| Block enhanced notifications. | The app keeps original notifications. |
| Send the same text twice at different times. | Both messages appear. |
| Send updates that include previously received messages. | The app does not add duplicate message previews. |
| Send messages from two members of one group. | The messages appear in one conversation when structured group data is available. |
| Send messages to conversations with the same title. | Each conversation keeps separate previews, settings, notification state, and LINE link. |
| Read a message preview. | LINE does not mark the message as read because of this action. |
| Open LINE through a notification or the app button. | The correct conversation opens when the original link remains available. |
| Recall a message after the app receives it. | The existing message preview remains available until removal or expiration. |
| Change the notification replacement setting. | New notifications follow the selected setting. |
| Mute a conversation. | The app dismisses new notifications for that conversation while enhancement remains enabled. |
| Change a muted conversation to a notification mode. | The app resumes enhanced notifications for new messages. |
| Leave a new conversation at its default. | Its enhanced notifications use the pop-up channel. Android settings control whether pop-ups appear. |
| Select notifications without pop-ups. | New enhanced notifications use the low-importance channel, with no pop-up or sound by default. |
| Reset per-chat controls. | Conversations return to the default pop-up mode, and mute settings are removed. |
| Disable conversation enhancement. | The app leaves new original notifications unchanged. |
| Remove all message previews. | The message previews and enhanced notifications disappear. |
| Stop and restart the app process. | The previous in-memory message previews are absent. Active LINE notifications can supply text again. |
| Wait until message previews expire. | The app removes expired text from its message storage. |
| Turn on App lock, leave the app, and return. | The lock screen appears before any page, Back leaves the app, and the recent-app preview shows no page. |
| Check the lock screen. | The display follows Android privacy settings. |
| Collapse and expand a notification with a conversation image. | The image appears in the system avatar position, with no second image inside the message content. The expanded view shows the conversation name and message history. |
| Receive a notification without a conversation image. | The enhanced notification uses the app icon and still shows its title and messages. |
| Inspect the APK manifest. | The network permissions are `INTERNET` and, in Gradle builds, `ACCESS_NETWORK_STATE` from the Google Play Billing Library’s dependencies, which also add `com.android.vending.BILLING`. The sticker image provider is not exported. |
| Open Control center → Support development in a demo build from the build script. | Support development shows that contributions are unavailable, with Try again, and nothing goes online. |
| Open the demo with `--es scenario support-tiers` in a build from the build script. | Support development lists the four amounts with fictional prices; tapping one does nothing, and nothing goes online. |
| Open the demo with `--es scenario support-thanks`, then again with animations turned off. | Support development opens, where the lovebirds fly in, say thank you, and fly off, leaving the thank-you message; with animations off, they stay as a still picture. |
| Open Report or suggest and tap Send message with fields empty, then with fictional details in the demo build. | Each empty field shows an error and nothing is sent; with every field filled, the demo build shows Message sent without going online. |
| Receive a sticker with Sticker images off. | The notification shows only LINE’s text, and the app makes no network request. |
| Receive a sticker with Sticker images on. | The notification shows the text first, then the sticker image in the Native conversation layout and the Bold sender names style. The conversation preview shows the sticker image instead of the text. Turning the setting off removes the image and deletes the cache. |

To test the icon apply flow after installing the app and test APK, run:

```bash
adb shell am instrument -w cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.AppIconFlowTest
```

This launches through the real launcher entry, applies White and Black, waits for delayed package-change broadcasts, checks that the screen and task remain open, verifies one enabled launcher icon and repeated Apply behavior, and restores the original icon settings. It takes about four minutes; let it finish, because stopping it early leaves the last tested icon applied.

Notification icon regression checks (requires the app and test APK installed):

```bash
adb shell am instrument -w cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.NotificationIconTest
```

Checks all 40 layout/color choices, monochrome artwork, matching lock-screen versions, saved-versus-applied selection, quiet refresh of visible notifications, preserved content and expiry, and dismissed notifications remaining dismissed.

Incoming-call pop-up checks with a fictional LINE call (requires the app and test APK installed):

```bash
adb shell am instrument -w cc.holey.linenotificationenhancer.test/cc.holey.linenotificationenhancer.CallAlertTest
```

Checks the silent call channel, LINE's buttons followed by Ignore, that a sound added by the user repeats, that nothing pops up while the setting is off or LINE's own pop-up is on, and that the pop-up clears when the call is in progress, ignored, or removed by LINE. It also checks that only **Full-screen call screen** adds the full-screen call screen, and that its buttons answer, decline, and ignore with a tap or, with **Swipe up** or **Swipe to center**, only with a full swipe or a screen reader click. Add `-e preview true` to leave the fictional pop-up visible and the setting on for a manual look, and also `-e fullscreen true` to choose the call screen; lock the device first to see it. The call screen shows **Swipe up**; add `-e gesture center` or `-e gesture tap` as well to preview **Swipe to center** or **Tap**.

## License

Released under the [GNU Affero General Public License v3.0](LICENSE) (AGPL-3.0). LINE is a trademark of LY Corporation; this project is not affiliated with LINE.
