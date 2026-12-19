# Contributing

Issues and pull requests are welcome. Notification Enhancer for LINE is an Android app written in Java; app source and resources are in `app/src/main/`, and local tests are in `tests/`. See the [README](../README.md) for the complete build, install, and feature documentation.

## Requirements

- Android SDK 36.1 (`android-36.1`) and build tools `36.1.0`
- JDK 17 or later (`java`, `javac`, `jar`, and `keytool`)
- Bash and Python 3
- Android platform tools (`adb`) and an Android emulator or device for integration testing
- Gradle `9.4.1` or later with Android Gradle Plugin `9.2.1` for Gradle and release builds (the repository has no Gradle wrapper)

## Before submitting a change

```bash
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
bash tools/test.sh
bash tools/build-debug.sh
```

`tools/test.sh` runs the local Java tests and checks the bilingual history files. `tools/build-debug.sh` builds and verifies the debug APK at `build/outputs/line-notification-enhancer-debug.apk`.

For Android source or resource changes, rebuild and reinstall the demo app on an emulator and check the affected screens with fictional messages:

```bash
bash tools/rebuild-and-reinstall.sh --mode demo -s EMULATOR_SERIAL
```

If a change affects notifications, navigation, language, theme, or app icons, also run the matching instrumentation tests listed in the README's [Verification](../README.md#verification) section. For changes to release configuration or R8 rules, also run `gradle :app:bundleRelease :app:lintRelease`.

## Guidelines

- Keep changes focused and add regression tests for behavior changes.
- Keep processing on the device. Network access is limited to the optional Sticker images download from LINE's sticker server and messages the person sends from Report or suggest to the holey.cc contact API; do not add other network use, analytics, advertising, or third-party runtime libraries. The Google Play Billing Library is the only runtime library, used only for Support development in Control center; the standalone build script replaces `ContributionBilling` with the stand-in in `app/src/standalone/java`, so keep both versions' members in step.
- Process notifications only from LINE (`jp.naver.line.android`), and check the source package before reading notification content.
- Use only fictional conversations in tests, screenshots, issues, and pull requests. Never include real LINE messages, contact names, avatars, or backup files.
- Keep English and Traditional Chinese (Taiwan) interface text and documentation consistent, including `README.md` and `README.zh-TW.md`.
- Record every change in the bilingual history files. Changes to the installed app go in `docs/update-history/app/`. Repository, tooling, test, and documentation changes go in `docs/update-history/project/`. The [AGENTS.md](../AGENTS.md) file describes the entry format and ordering rules.
- Do not commit build output, signing keys or credentials, local paths, logs, or exported `.lne` backups.
