# Privacy

Notification Enhancer for LINE processes everything on your Android device. It has no account and no advertising or analytics. Its only third-party runtime library is the Google Play Billing Library, used for the optional Support development contribution; see [Support development](#support-development). It does not upload notification content, message previews, or settings. Its only network uses are messages you choose to send from Report or suggest, see [Report or suggest](#report-or-suggest), and the optional Sticker images setting, which is off by default; see [Sticker images and network use](#sticker-images-and-network-use). The app is not affiliated with LINE.

The official privacy policy is published at <https://holey.cc/Tools/NotificationEnhancerForLINE/Privacy>. This file describes the same behavior for people reading the source code.

## Notification access

Android shares posted notifications with the app only after you enable notification access for it. Notification access can expose notifications from other apps, so the app checks the source package first. It ignores every notification that does not come from LINE (`jp.naver.line.android`). From LINE message notifications, it uses the preview text, conversation names, sender names, avatars, and the links back to the original conversations.

The app cannot read messages that LINE does not include in a notification. It cannot read earlier chat history or attachments that have no text.

Starting in version 1.2.0, if you turn on **Pop up when LINE’s pop-ups are off** in **Control center → LINE calls** (called **Pop up LINE calls when LINE’s pop-ups are off** in version 1.2.0), the app also reads the caller name, avatar, and LINE’s Answer and Decline buttons from LINE's incoming-call notification, and checks whether Android will pop up that notification. It uses them only to show its own call pop-up while the call rings. Call details are not stored, and Answer and Decline send LINE's own actions. The setting is off by default. Reading a preview in the app does not open LINE and does not mark messages as read. You can revoke notification access in Android Settings at any time.

## Other permissions

- **Internet** (`INTERNET`): used only to send a message you write in Report or suggest, and by the optional Sticker images setting to download sticker images from LINE's sticker server.
- **Google Play billing** (`com.android.vending.BILLING`) and **View network connections** (`ACCESS_NETWORK_STATE`): starting in version 1.2.2, added by the Google Play Billing Library and the Google libraries it needs, for Support development.
- **Post notifications** (`POST_NOTIFICATIONS`): shows the enhanced conversation notifications.
- **Request battery optimization exemption** (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`): lets the app ask Android, after you choose Allow on the Battery optimization card, to let it run in the background so conversation notifications arrive on time. It reads no data, and you can change it later in App info → Battery.
- **Full-screen notifications** (`USE_FULL_SCREEN_INTENT`): starting in version 1.2.0, used only for **Full-screen call screen** for LINE calls on the lock screen, which is the default starting in version 1.2.7 when you turn on call pop-ups, so a locked phone can show the call screen. It reads no data. On Android 14 and later you allow it in Android settings.
- **Biometrics** (`USE_BIOMETRIC`): starting in version 1.2.8, used only for the optional **Fingerprint or face unlock** of App lock. Android shows the prompt and tells the app only whether it succeeded; the app never receives fingerprint or face data.
- **Detect screen capture** (`DETECT_SCREEN_CAPTURE`): on Android 14 and later, lets the app notice a screenshot and show a reminder. It does not access or keep the captured image.

You can decline or revoke these permissions; only the related feature stops working.

## Report or suggest

Starting in version 1.2.2, **Control center → Report or suggest** has a contact form. Nothing is sent until you tap **Send message**. The app then sends the email address, subject, and message you entered, and your name if you gave one, over HTTPS to `holey.cc` (`POST /api/NotificationEnhancerForLINE/Contact`), together with the app version unless you turn off **Include app version**. Only if you turn on **Include device info**, which is off by default, it also sends the device manufacturer and model, the manufacturer’s OS version (such as One UI 9.0), the Android version, and the API level. The website forwards the message to the developer through Telegram and does not save it. The app does not keep a copy and sends no notification content, message previews, conversations, or settings. The screenshot demo build only pretends to send.

## Support development

Starting in version 1.2.2, **Control center → Support development** (in **About** before version 1.2.5) offers an optional one-time contribution through Google Play. Every feature stays free, and contributing unlocks nothing. When you open Support development, the app uses the Google Play Billing Library to ask the Google Play Store app on your device for the contribution amounts and prices (products `sponsor_tier_1` to `sponsor_tier_4`; `support_development` before version 1.2.6). Google Play checkout opens only when you tap an amount (**Contribute** before version 1.2.6), and Google Play handles the payment, so the app never sees payment details. The app receives the purchase status and purchase token, consumes completed contributions so you can contribute again, and keeps the 20 most recent purchase tokens in private `SharedPreferences` so that it thanks you once per contribution. While a contribution is pending or unfinished, the app checks with Google Play whenever you open it, until the contribution is finished. The Google Play Billing Library can send Google diagnostic information about these billing requests, under Google's privacy policy. Message text, names, conversations, and settings are never shared with Google Play. Builds from the standalone build script do not include the library and never contact Google Play.

## Sticker images and network use

Starting in version 1.1.0, **Control center → Notifications → Sticker images → Show sticker images** can show the sticker itself instead of only “sent a sticker.” The setting is off by default, and the app turns it on only after explaining how the download works and you choose **Turn on**. Starting in version 1.2.9, app settings backups include this setting; if importing one would turn it on, the import confirmation gives the same explanation first. When it is on and a LINE notification includes a sticker's public image address, the app downloads that image over HTTPS from LINE's sticker server (`line-scdn.net`) without following redirects. Starting in version 1.2.2, the app's conversation preview also shows sticker images, and opening it downloads a sticker image that is not cached yet. The request lets LINE see your device's IP address and the sticker's image address; message text, names, conversations, and settings are never sent.

Downloaded images are re-encoded and kept in the app's private cache, up to 200 images, and are deleted when you turn the setting off or clear all previews. Message previews saved to local storage keep the sticker's image address. Android's notification UI receives temporary read-only access to the image of a sticker shown in a notification. With the setting off, the app makes no network requests for stickers.

## Data stored on the device

- **Message previews:** Written to the app's private storage by default (**Local device storage**), so they survive updates and restarts and are deleted when you uninstall the app. If you select **Memory only** in **Control center → Storage & privacy → Message preview storage**, previews stay in process memory instead and are lost when the app process stops. The app keeps up to 50 conversations and, by default, 100 previews per conversation; **Control center → Storage & privacy → Message limit** changes this to 1–500 or Unlimited. Preview auto-clear defaults to Never and can be set to 1, 3, 7, or 30 days.
- **Conversation links:** These are always kept in process memory only.
- **Conversation avatars:** Starting in version 1.2.1, these follow **Message preview storage**. With **Local device storage**, the avatar from LINE's notification is also saved in the app's private storage, so it survives restarts; with **Memory only**, it stays in process memory. An avatar is kept only while its conversation is listed, and is deleted when the conversation is removed, when previews are cleared, or when you switch to **Memory only**. Starting in version 1.2.4, the avatars of group members in LINE's notifications are kept the same way, with their group. Avatars are never included in backup files.
- **Settings:** Stored in private Android `SharedPreferences`. These include app preferences, conversation identifier hashes, configured conversation names and types, enhancement settings, notification modes, and temporary mute end times. The hashes identify conversations; they do not encrypt message content.
- **App lock:** Starting in version 1.2.8, if you turn on **Control center → Storage & privacy → App lock**, the app stores a salted hash of your PIN or pattern, the lock's settings, and the number of recent wrong attempts in its own private `SharedPreferences` file. Backups never include them, and turning App lock off deletes them.
- **Backups:** **Export backup** writes the settings you select, and message previews only if you opt in, to a `.lne` file at a location you choose through Android's file picker. Backup files are not encrypted. They remain until you delete them, and clearing previews in the app does not delete them.

The app excludes all of its data from Android cloud backup and device-to-device transfer.

## Data kept by Android

- Enhanced notifications are stored by Android and can remain after the app process stops. Notification auto-clear defaults to Never and can be set to 1, 3, 7, or 30 days after the latest message.
- On Android 11 and later, Android can cache conversation shortcut names and avatars. These shortcuts contain no message text or LINE links. The app removes expired shortcuts during periodic cleanup. It removes all of its conversation shortcuts when you clear previews or when notification access disconnects.
- Screenshots and recent-app previews can show visible message text. **Control center → Storage & privacy → Screen privacy** can block screenshots of the app, and, starting in version 1.2.8, App lock hides the app's pages in recent-app previews. On Android 14 and later, the app can detect a screenshot and show a reminder, but it does not access or keep the captured image.
- Lock screen visibility of notifications follows your Android notification settings.

## Your controls

- **Clear all previews** removes captured messages, enhanced notifications, conversation shortcuts, and cached sticker images.
- **Delete conversation** removes the history, saved settings, enhanced notification, and shortcut of a single conversation.
- **Reset per-chat controls** restores per-chat settings to their defaults.
- Uninstalling the app deletes all of its private data. Exported backup files are not deleted.

None of these actions changes or deletes messages in LINE.

## Contact

Send privacy questions to <contact@holey.cc>.
