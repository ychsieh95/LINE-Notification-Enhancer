# Security Policy

## Supported versions

Security fixes are provided for the latest version published on Google Play. Older builds, including builds with the previous application ID `com.holey.lineenhancer`, are not supported.

## Reporting a vulnerability

Email <contact@holey.cc> with a description of the issue, the affected version (**Control center → About**), your Android version and device, and the steps to reproduce it. Do not report vulnerabilities in a public issue.

Use only fictional messages in reports. Do not include real LINE messages, contact names, avatars, notification content, or exported `.lne` backup files.

## Scope

Notification Enhancer for LINE is designed with these security properties:

- **Minimal network access.** The app declares the `INTERNET` permission for two uses. Report or suggest sends a message the person writes, only when they tap Send message, as JSON over HTTPS to `https://holey.cc/api/NotificationEnhancerForLINE/Contact` without following redirects. The optional Sticker images setting, which is off by default, downloads public sticker images over HTTPS from LINE's sticker server (`line-scdn.net`), with no redirects, a size limit, and re-encoding before caching. It includes no analytics or advertising. Starting in version 1.2.2, its only third-party runtime library is the Google Play Billing Library, which talks to the Google Play Store app on the device for the optional Support development contribution in Control center, and brings in Google libraries that can send Google diagnostic information about billing requests. Any other network access is out of scope for the app's design.
- **Notification access limited to LINE.** `LineNotificationService` requires `BIND_NOTIFICATION_LISTENER_SERVICE`, so only Android can bind to it. The service checks the source package before it reads notification content and ignores every package except `jp.naver.line.android`.
- **No exported data interfaces.** Only the launcher entries and the notification listener service are exported, plus, in Gradle builds, AndroidX's `ProfileInstallReceiver`, which requires the `DUMP` permission that only the system and ADB hold. All other activities, including the Google Play Billing Library's, are internal, and the app has no content providers or broadcast receivers that other apps can call.
- **Private storage only.** Settings and optional message previews are stored in app-private storage. Conversation links stay in memory. Conversation avatars follow the message preview storage setting. App data is excluded from Android cloud backup and device-to-device transfer.
- **User-initiated file access.** Backups are read and written only through Android's file picker after an explicit export or import. Imports are limited to 8 MB, and the complete file is validated before any data changes. Backup files are not encrypted, so users must keep them private.
- **Opening LINE.** The app opens a conversation in LINE only through the link that LINE itself supplied in its notification, and only after the user chooses to open it.
- **App lock.** Starting in version 1.2.8, an optional PIN or pattern, with optional fingerprint or face unlock through Android's `BiometricPrompt`, covers every app page. Only a salted PBKDF2 hash is stored, and repeated wrong attempts need longer waits. It protects against someone using an unlocked phone; it does not encrypt stored previews and does not cover notifications or the incoming-call screen.
- **Screen privacy.** Users can block screenshots and screen recording of the app in **Control center → Storage & privacy → Screen privacy**.

Issues in LINE, in Android, or in a device manufacturer's notification system are outside the scope of this project. Report them to their vendors. See [PRIVACY.md](PRIVACY.md) for what the app stores and where it stores it.
