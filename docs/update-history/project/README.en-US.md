# Project history (English — US)

[繁體中文（台灣）](README.zh-TW.md) | [App update history](../app/README.en-US.md)

This file records repository, tooling, documentation-maintenance, test-infrastructure, and coding-agent changes that do not belong in the update history bundled with the app. Use the same version groups and English-title ordering rules as the app history, keep this file aligned with README.zh-TW.md, and do not bundle either project-history file into the APK.

## 1.2.12 (2026-12-30)

### 1.2.12 production release

Prepared the 1.2.12 Google Play Production release with version code 33 and the 2026-12-30 release date. The release introduces the Technology and Lovebirds themes. Updated the bilingual release documentation and archived the signed Play upload bundle, matching R8 mapping, and verification records in releases/version-33 (1.2.12). Marked the left and right placement of the Lovebirds menu decoration as intentional so that the release lint check reports no issues.

### Agent instructions for deploying the website

The agent instructions in both languages now describe how to deploy the HoleyCC website by pushing its image and recreating its container on the server with the docker-operate.sh scripts, when to do it, and how to check the live page afterwards.

### Screenshot refresh for 1.2.12

Copied the screenshot set to docs/store-listing/screenshots/version-33 (1.2.12), keeping every earlier set unchanged, and updated the English and Traditional Chinese README links. Recaptured the seven English (US) and Traditional Chinese (Taiwan) app screens on an Android 16 emulator from the release source with fictional data, and copied them to the HoleyCC website. capture.sh now also captures the conversation list in the Technology theme and Appearance in the Lovebirds theme. In all six Play Store styles, the 05 panel now shows these two captures as overlapping phones with its existing copy, over the background rebuilt from each style's source panorama. The other six panels keep their composition and copy, with only the embedded app capture replaced.

### Theme documentation and verification

The bilingual README files describe the app themes and how their settings are saved. The debug demo can open an empty conversation list and preview a chosen theme using fictional or empty data. The Lovebirds demo has repeatable perching and flight scenes and can show each menu decoration on demand. The theme device test checks that the Lovebirds background stays behind the controls and checks the new palettes and the circuit-board background in Light and Dark and verifies that returning to Classic restores its saved accent.

## 1.2.11 (2026-12-28)

### 1.2.11 production release

Prepared the 1.2.11 production release with version code 32 and the 2026-12-28 release date, which adds swiping and dragging to the LINE call buttons and keeps the buttons visible on short screens and in landscape. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records in releases/version-32 (1.2.11). All earlier release archives and the 1.2.4 screenshots are unchanged.

### Call screen gesture tests

The call device test now touches the real call screen buttons in all three modes. It checks that a tap, a short drag, a drag in another direction, and a cancelled swipe do nothing with Swipe up and Swipe to center, and that a full swipe or a screen reader click uses the button once. It also checks that no button is cut off and that the sides follow the button order. Previews show Swipe up; add `-e gesture center` or `-e gesture tap` for the other choices. Local tests cover the swipe rules and backup format v21, and the navigation test covers the new choice on LINE calls, its import and export, and dragging the call buttons into a new order. The call device test also runs on Android 11 and earlier again, where it stopped at a class that only Android 12 and later have.

## 1.2.10 (2026-12-26)

### 1.2.10 production release

Prepared the 1.2.10 production release with version code 31 and the 2026-12-26 release date, which replaces LINE notifications faster, stores previews more reliably, and keeps settings missing from older backups. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records in releases/version-31 (1.2.10). All earlier release archives and the 1.2.4 screenshots are unchanged.

### Android lint and compatibility checks

Use version checks at calls to newer Android APIs, distinct call icon names and quantity resources for the PIN and pattern instructions. The theme test uses the notification page title so the unused Settings title could be removed. Device tests now check screen reader traversal, available reorder actions and the full-screen permission link. Local lint annotations document views built in Java, physical swipe directions, drag-only handles, background lock writes, the Android 8.0 call-screen fallback, inlined line-breaking constants, optional manufacturer version lookup and the user-initiated battery exemption request.

### Code cleanup and corrected comments

Removed three unused row helpers from `InformationActivity`. The manifest comment for the `INTERNET` permission now also mentions Report or suggest, and the header of `tools/log-block.sh` describes this repository instead of files from another project.

### More reliable device tests

The icon and navigation device tests no longer fail when an Android error dialog, such as "System UI isn't responding" on a virtual device that has just started, takes the focus from the app: they close the dialog and continue, and still fail if the app itself hides its page. The navigation test also waits for the conversation list to be laid out and for scrolling to settle, and the notification test waits for Android to show a posted notification before checking it. The English README now says that the icon test takes about four minutes.

### Notification replacement measurements and tests

The demo build supports opt-in timing with `adb shell setprop log.tag.ReplacementTiming DEBUG`. The `ReplacementTiming` log reports microseconds per stage from listener entry through the cancellation request, without message content or identifiers. Device tests cover shortcut reuse, renames, avatar changes, system removal, and pending avatar writes during deletion or a switch to memory-only storage.

### Preview and import regression tests

Added checks for large histories, equal timestamps, out-of-order arrivals, immediate trimming of saved messages, unchanged avatars, sticker cache cleanup, and downloads that finish after clearing. Backup tests cover older field availability and explicit off values. Device tests check that combined settings refreshes preserve notification timestamps and stay quiet.

### Preview saving tests

The local tests now check that `MessageBuffer` reports a change exactly when its content changes. The notification device test checks that unchanged previews are not written again, that the periodic cleanup removes expired text from the preview file, and that a missing file is written again.

### Website update history sync script

Adds `tools/sync-history.sh`, which copies both app history files to the HoleyCC project and the holey.cc server, verifies them, and checks that the live update history page shows the newest released version. The server and folders come from an ignored `.env` file, described by `.env.example`, and both READMEs explain how to use it. The agent instructions in both languages now use the script after a release instead of copying the files by hand.

## 1.2.9 (2026-12-23)

### 1.2.9 production release

Prepared the 1.2.9 production release with version code 30 and the 2026-12-23 release date, which backs up more settings, shows hidden conversations again on reset, and updates every conversation that waits for the same sticker image. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records in releases/version-30 (1.2.9). All earlier release archives and the 1.2.4 screenshots are unchanged.

### Backup, reset, and sticker download tests

The local tests now cover backup format v20, importing v19 files, and conversations that wait for the same sticker download. The device test checks that the call, sticker image, sort, and screenshot settings are exported and imported, and that Reset per-chat controls unhides conversations.

### Corrected backup documentation and code comments

Both READMEs now give the current backup format and the settings that backups include and leave out, and PRIVACY.md explains how importing a backup can turn on Sticker images. The comment about how captured messages are stored and the manifest comment about the call pop-up’s Ignore button are corrected.

## 1.2.8 (2026-12-20)

### 1.2.8 production release

Prepared the 1.2.8 production release with version code 29 and the 2026-12-20 release date, which adds App lock. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-29 (1.2.8), keeping every earlier release archive and the 1.2.4 screenshots unchanged.

### Agent instructions for publishing to GitHub

The agent instructions in both languages now describe how to publish to the GitHub repository from a separate public branch, so that the local development history and its commit messages are never uploaded. They also cover updating the published history, recovering from a rejected push, reviewing files before they become public, the release workflow, and the GitHub signing key.

### App lock tests and documentation

The local tests now cover the app lock’s rules: valid PINs and patterns, hashes, waits after wrong attempts, and when the app locks again. Both READMEs, PRIVACY.md, and SECURITY.md describe App lock and the USE_BIOMETRIC permission.

### GitHub releases with a signed APK

A GitHub Actions workflow now publishes a signed APK and its checksum when a new version reaches main on GitHub, with that version's changes in English and Traditional Chinese as the description. The first release, 1.2.7, lists every feature instead. The APK uses its own signing key, separate from the Google Play upload key. Both READMEs describe the workflow, the signing certificate, and how to switch between the GitHub and Google Play versions.

## 1.2.7 (2026-12-19)

### 1.2.7 production release

Prepared the 1.2.7 production release with version code 28 and the 2026-12-19 release date, which makes the full-screen call screen the default and moves Support development to App information. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-28 (1.2.7), keeping every earlier release archive unchanged.

### Full-screen call screen default documentation and test

Both READMEs and PRIVACY.md describe the full-screen call screen as the default for LINE calls on the lock screen starting in version 1.2.7. CallAlertTest checks the new default, and that Notification does not open the call screen.

### Support development location documentation and test

Both READMEs describe Support development under App information. NavigationPresentationTest checks that it sits between Report or suggest and About.

## 1.2.6 (2026-12-19)

### 1.2.6 production release

Prepared the 1.2.6 production release with version code 27 and the 2026-12-19 release date, which offers four contribution amounts in Support development. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-27 (1.2.6), keeping every earlier release archive unchanged.

### Contribution tier products, documentation, and demo

Contributions now holds the four consumable one-time product IDs sponsor_tier_1 to sponsor_tier_4, and still finishes purchases of the earlier support_development product. Both versions of ContributionBilling take the tier for prices and checkout. ContributionsTest checks the product IDs, their order, and that every tier is consumed. The new debug-only support-tiers demo scenario lists the tiers with fictional prices in builds from the build script. Both READMEs, PRIVACY.md, and the screenshot guides describe the amounts and the scenario.

## 1.2.5 (2026-12-19)

### 1.2.5 production release

Prepared the 1.2.5 production release with version code 26 and the 2026-12-19 release date, which moves Support development to its own page under App settings, keeps that page in place while trying again, and keeps button labels centered. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-26 (1.2.5), keeping every earlier release archive unchanged. Rebuilt the bundle before upload to add the single card for missing notification access, and kept the first build in superseded-build-1122 in the same directory.

### Agent instructions for Support development

The agent instructions in both languages now say that the Google Play Billing Library is used only for Support development in the Control center instead of in About.

### Image processing with Codex

CLAUDE.md now says that Claude Code can hand image processing to Codex with codex exec, and must inspect every resulting image before reporting the task complete.

### Missing notification access documentation and test

Both READMEs now describe the single Notification access needed card in Conversations and the Control center. NavigationPresentationTest checks that the setup card takes the status pill's place while access is missing, and that the Control center does not repeat Finish setup.

### Support development location

Both READMEs, PRIVACY.md, SECURITY.md, CONTRIBUTING.md, and the screenshot guides now describe Support development under App settings in the Control center instead of in About. The support-thanks demo scenario opens the new page, and NavigationPresentationTest checks that the Control center opens it.

## 1.2.4 (2026-12-18)

### 1.2.4 production release

Prepared the 1.2.4 production release with version code 25 and the 2026-12-18 release date, which adds group member and OpenChat pictures, group initials on notifications, chat types from LINE's notifications, and shorter conversation options. Added group member avatars to docs/PRIVACY.md. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-25 (1.2.4), keeping every earlier release archive unchanged. Copied the screenshot set to docs/store-listing/screenshots/version-25 (1.2.4), keeping every earlier set unchanged, and updated the English and Traditional Chinese README links. Recaptured the seven English (US) and Traditional Chinese (Taiwan) app screens on emulator-5554 from the release source with fictional data, with the conversation list in its default Compact view instead of Detailed, and copied the same captures to the HoleyCC website. Replaced the embedded app capture in all seven panels per locale of the six Play Store styles, cobalt-grid, emerald-panorama, feature-graphic-flow, lavender-glass, simple-ivory, and sunrise-paper, at each panel's exact original scale and position, keeping each style's background, composition, frame, rounded corners, and copy.

### Conversation options help test

NavigationPresentationTest now checks that the conversation options leave out the Pin to top and Hide from Conversations explanations, and that each has a labelled ? button that does not change its switch.

### Group member picture test

NotificationPresentationTest now checks that one-to-one chats and OpenChats keep LINE's picture, that group members' pictures are read, kept separately from the group, shown beside their messages on native notifications, and removed with their conversation, that members without a picture keep none, and that a group without a picture shows its initial as the notification picture.

### LINE chat type test

NotificationPresentationTest now checks that LINE's chat identifier prefixes and OpenChat flag mark one-to-one chats, groups, multi-person chats, and OpenChats, that notifications without them or with an unknown prefix fall back to the notification's layout, and that only OpenChats are taken as OpenChats.

### Navigation test reliability

NavigationPresentationTest no longer fails with missing message bubbles after an earlier run was stopped partway: it deletes its fictional conversations from the saved previews before and after each run. A failed check is now reported and cleaned up after instead of crashing the app, and waiting for the app to become idle has a time limit, so endless animations can no longer make the test hang on a slow virtual device.

### Outdated fragment library

The Gradle build now uses version 1.8.9 of androidx.fragment instead of 1.1.0, which Google Play Console reported as outdated. The library comes in through the Google Play Billing Library, and the app does not use it directly. The related androidx.activity and androidx.profileinstaller libraries are updated with it, and no library is added.

## 1.2.3 (2026-12-14)

### 1.2.3 production release

Prepared the 1.2.3 production release with version code 24 and the 2026-12-14 release date, which makes Open in LINE on notifications close the notification shade. Updated the bilingual release documentation and the README current release, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-24 (1.2.3), keeping every earlier release archive unchanged.

## 1.2.2 (2026-12-13)

### 1.2.2 production release

Prepared the 1.2.2 production release with version code 23 and the 2026-12-13 release date. Updated the bilingual release documentation, the README current release, and both Play Store full descriptions, which now list hiding conversations and include messages sent from Report or suggest in the network use. Archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-23 (1.2.2), keeping every earlier release archive unchanged. Copied the screenshot set to docs/store-listing/screenshots/version-23 (1.2.2), keeping version-22 (1.2.1) and version-21 (1.2.0) unchanged, and updated the English and Traditional Chinese README links. Recaptured the seven English (US) and Traditional Chinese (Taiwan) app screens on emulator-5554 from the release source with fictional data, so they show the Control center groups and the current Conversations, Notifications, Appearance, Notification layout, and App icon pages, and copied the same captures to the HoleyCC website. Replaced the embedded app capture in all seven panels per locale of the six Play Store styles, cobalt-grid, emerald-panorama, feature-graphic-flow, lavender-glass, simple-ivory, and sunrise-paper, at each panel's exact original scale and position, keeping each style's background, composition, frame, rounded corners, and copy. The 01 panel subtitle in every style now reads On-device. No ads, no analytics. in English and 全程裝置端處理，無廣告與分析追蹤。 in Traditional Chinese instead of saying the network is used only for stickers, redrawn in each style's original typeface, size, and color.

### AGPL-3.0 License

The project is now released under the GNU Affero General Public License v3.0 instead of the MIT License. LICENSE contains the official AGPL-3.0 text, and the license badge and License section in both READMEs name the new license. Both READMEs also describe the new Open source section in About.

### Claude Code instructions without duplicates

CLAUDE.md now only imports AGENTS.md and adds the Claude-specific rule against AI attribution lines; it no longer repeats the history routing and commit message wrapping rules that AGENTS.md already states.

### Documentation for in-app contact messages

The README files, PRIVACY.md, SECURITY.md, CONTRIBUTING.md, AGENTS.md, and AGENTS.zh-TW.md now describe the second network use: messages sent from Report or suggest to the holey.cc contact API, in addition to the optional Sticker images download. The README device tests add a check of the form's validation and the demo build's simulated sending.

### Google Play Billing for Support development

Added the Google Play Billing Library 9.2.1 as the app’s only runtime dependency, for the Support development contribution, with the consumable one-time product ID support_development kept in Contributions. The standalone build script, which has no dependencies, now compiles a stand-in ContributionBilling from app/src/standalone/java that reports contributions as unavailable. New ContributionsTest checks which purchases are consumed or left pending, duplicate tokens, the retry schedule, and the bounded token ledger. The agent instructions in both languages now name the library as the only allowed runtime library and ask to keep both ContributionBilling classes in step, both READMEs describe Support development, its privacy, its build behavior, and its verification, and PRIVACY.md, SECURITY.md, CONTRIBUTING.md, and both Play Store full descriptions no longer say the app has no third-party runtime libraries. The debug-only screenshot demo adds a support-thanks scenario that opens About and plays the lovebirds’ thank-you without a purchase, and the screenshots README describes it for manual checks.

### Google Play listing link

Adds a Google Play badge, the official "Get it on Google Play" badge image, and a link to the published app listing to both READMEs. The Install the app section in both READMEs now opens with a link to the Google Play listing before the steps for installing a build from source.

### Hidden conversation tests and documentation

The backup tests cover the hidden flag added in backup format version 19, including v18 files importing with every conversation shown and invalid hidden values being rejected. The gesture tests check that Hide or unhide is offered for swipes and long presses and slides the row away, and the device tests check that the actions sheet offers Hide or Unhide, that a hidden conversation leaves Conversations for Hidden conversations through the row at the end of the list without a filter chip, and that unhiding the last one and pressing Back return to Conversations. Both READMEs describe Hidden conversations and the new Hide or unhide gesture action.

### Ignored local tool folders

The .gitignore file now ignores the local .agents, .aws, and .codex folders, so credentials or settings that coding agents or cloud tools store there cannot be committed.

### Keep every release build

The agent instructions in both languages now forbid deleting, renaming, moving, or overwriting an earlier release build archive under releases/, including when rebuilding, re-signing, or cleaning up, so every version keeps both its release build and its screenshot set.

### Manufacturer settings screenshots from remote devices

Adds step-by-step English (US) and Traditional Chinese (Taiwan) screenshots of the notification access, notification permission, battery optimization, background activity, auto-start, and maker battery settings, captured with Android Device Streaming on a real Google Pixel 9, Samsung Galaxy A16 5G, Redmi Note 13 Pro 5G, OPPO A79 5G, and OnePlus Nord CE 2 Lite 5G, together with the app's own screens. The tools/device-streaming scripts reserve, connect, and release remote devices from the Android CLI without Android Studio, and the new ui.sh chains taps, scrolls, and named screenshots. docs/manufacturer-settings/README.md and README.zh-TW.md document the setup, cost, verified navigation paths per device, and differences found between the app's instructions and the devices. A website-light set per device holds the HoleyCC Setup guide steps in the app's light appearance with the green accent, captured with the build that keeps sheet buttons above the navigation bar, which confirmed that fix on the Samsung, Xiaomi, OPPO, and OnePlus phones. connect.sh now sorts and compares device lists in byte order, so it finds the new serial even when another device with an uppercase serial is connected.

### OS version tests

OsVersionsTest checks how Report or suggest names the device and the manufacturer's system version: the manufacturer keeps the phone maker's spelling and is not repeated before the model, and One UI codes such as 90000, 60100, and 50101 become One UI 9.0, 6.1, and 5.1.1, HyperOS, MIUI, OxygenOS, ColorOS, realme UI, MagicOS, EMUI, and vivo systems are recognized from their properties, and stock Android has no separate OS version. tools/test.sh runs it with the other local tests.

### Phone maker tests

The local test script now also checks how phone manufacturers and brands map to the maker-specific steps on the Permissions page, including Redmi, POCO, realme, OnePlus, iQOO, and Honor phones, and that other phones get none. The README setup steps also describe these maker-specific items in both languages.

### README Control center groups

The English and Traditional Chinese READMEs describe the Control center's new Notifications & conversations and App settings groups.

### README note on the repository name

Both READMEs now explain why the repository and package still use the earlier LINE Notification Enhancer name while the app is called Notification Enhancer for LINE: Google Play flagged the earlier name under its Impersonation policy, and the repository and package names stay unchanged so existing installs, links, and backups keep working.

## 1.2.1 (2026-12-08)

### 1.2.1 production release

Prepared the 1.2.1 production release with version code 22 and the 2026-12-08 release date. Updated the bilingual release documentation, the README current release, and both Play Store full descriptions with pinned conversations, swipe and long press actions, chat-style conversations with the long message hint, and the call and notification button order. Archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-22 (1.2.1). Copied the screenshot set to docs/store-listing/screenshots/version-22 (1.2.1), keeping version-21 (1.2.0) unchanged, and updated the English and Traditional Chinese README links. Recaptured the seven English (US) and Traditional Chinese (Taiwan) app screens on emulator-5554 from the release source with fictional data, so they show the redesigned Control center, conversation list, chat-style conversation, Notifications, Appearance, Notification layout, and App icon pages, and copied the same captures to the HoleyCC website. Replaced the embedded app capture in all seven panels per locale of the six Play Store styles, cobalt-grid, emerald-panorama, feature-graphic-flow, lavender-glass, simple-ivory, and sunrise-paper, at each panel's exact original scale and position, keeping each style's background, composition, frame, rounded corners, and copy.

### Call button order tests

CallRulesTest now checks that all six call button orders are offered, that each button's position follows the chosen order, that LINE buttons other than Answer and Decline sit just before Ignore, and that a missing or unknown order falls back to Decline, Ignore, Answer. The CallAlertTest device check builds the Notification pop-up in every order and checks its buttons, expects Ignore between Decline and Answer by default, and restores the user's own order afterwards, so -e preview true shows a fictional call in the order chosen on Home.

### Device tests for the redesign

Updated the device tests for the redesigned app. NavigationPresentationTest now starts on Conversations and checks its status, search, and list; runs the quick notification mode menu under each Card while changing mode choice with a sheet that is at most 560 dp wide, and checks that choosing a mode saves it; checks the reading view's rule card, three-option mode selector, chat bubbles that name each sender's run once, the Open in LINE bar below the messages, and Back to the list; and opens the Control center, checks that its Appearance row names the language, and opens every page it leads to, including Notification layout from Notifications and App icon from Appearance, with page-specific checks. The backup check uses the new Include message previews switch, the delete check expects a filled red Delete button, and the permission button check still lays out the page at twice the text size in a 280 dp window. ThemePresentationTest checks each accent's page, surface, and accent colors in light and dark, builds its sample dialog with the Got it button now that the OK label is gone, and the page's way back or forward instead of the bottom menu, AppIconFlowTest and the theme checks read selectable tiles as Checkable, and LanguageSettingsTest changes the language on Appearance. NavigationPresentationTest also checks that the View type and Card while changing mode tiles show and save the choice, that Try it opens the real menu by itself and saves nothing, and that the live preview pins under the app bar with as many rows as fit in half the window's height and at least one, that its handle's Show more and Show fewer actions change and save the number of rows, follows an icon style change, collapses and expands, leaves the options in place when the view type changes, and is gone at the end of the page and back at the top; its quick mode menu checks now reach the menu through ModeMenu, the class that Conversations and Try it share. NotificationPresentationTest also checks that turning processing off keeps a conversation's previews and avatar, and checks conversation avatar storage: with Local device storage an avatar is saved and reloads after a simulated restart, switching to Memory only deletes the stored copies, and an avatar is removed when its conversation is no longer listed or is deleted.

### Documentation for the redesign

Updated both READMEs, the privacy policy, and the security policy for the new structure: Conversations as the first page, the Control center and its pages, the reading view, filters and Sort and view, the two-pane layout on wide screens, and the new paths to every setting. The README device test descriptions cover the new navigation test and the -e preview_only option. Both READMEs, the in-app privacy text, the privacy policy, and the security policy now say that conversation avatars follow Message preview storage instead of always staying in memory.

### Keep every release's screenshots

AGENTS.md and AGENTS.zh-TW.md now have coding agents copy the latest screenshot set to a new directory for each release instead of renaming it, and forbid deleting, renaming, moving, or overwriting an earlier release's screenshot set, so every release keeps its own screenshots.

### Local build mode

Added a local mode to tools/build-debug.sh, tools/install-debug.sh, and tools/rebuild-and-reinstall.sh. It builds the production source without demo tools as the cc.holey.linenotificationenhancer.local package, signed with its own key in .signing/local.jks, so the current source installs beside the Play Store app on a personal phone. Its launcher icon and notification access entry are labeled Notification Enhancer (Local) in English and 通知強化（本機） in Traditional Chinese, while the text inside the app stays unchanged. Documented it in both READMEs.

### Long message hint tests

A new local test, TruncatedMessagesTest, checks which messages count as cut off at LINE's 1,024-character limit. NotificationPresentationTest checks that a cut-off message appears unchanged, without the hint, with Native conversation, Standard text, Message list, and Bold sender names. Its preview mode accepts long=true to post a fictional long message, also saved to the app's previews so the conversation view can be checked, and style to choose the custom layout style. Both READMEs describe the new options. tools/test.sh runs the new test.

### Notification button order tests

A new local test, NotificationActionsTest, checks the saved order of the notification buttons: every button must appear exactly once, an invalid order falls back to the default, and moves stay within the list. The backup test checks that the order round-trips in v16 files, that an invalid order is rejected, and that v15 files keep their other choices with the default order. NotificationPresentationTest checks that notifications add their buttons in the chosen order and fall back to the default for an invalid one, and NavigationPresentationTest moves a button with the handle's Move down and Move up actions, checks the saved order and the list, and restores the original order. tools/test.sh runs the new test.

### Photo, video, and file limits

The Limits section of both READMEs now explains why photos, videos, and files cannot be previewed: LINE's notification carries only a text such as "sent a photo", the content itself is stored on LINE's server where only the signed-in LINE app can open it, and the app has no permission to access it.

### Pinned conversation tests

The backup test checks that pins round-trip in backup version 17, follow the conversation settings section, and that version 16 files import unpinned. The device test checks that a pin applies to only its conversation, keeps a conversation without other settings listed, and is removed by unpinning and by deleting the conversation. Screenshot demo mode keeps pins in memory, so trying them never changes real settings.

### Quick notification mode menu tests

The Navigation presentation device test now opens the quick notification mode menu from the lowest visible card in a fictional Compact conversation list under each Card while changing mode choice. It checks that the menu opens from the bottom edge, that the card ends above the menu, or stays in place with the conversation named in the menu, that only the scrolling choice moves the list, and that closing the menu removes it and returns the list to its position. A new local test, ModeMenuMotionsTest, checks the choices and where a covered card floats or scrolls to, and the backup test checks that the choice round-trips in v15 files, that an invalid choice is rejected, and that v14 files fall back to the default. Pass `-e hold_mode_menu_ms MILLISECONDS` to keep the menu open long enough to capture a screenshot.

### Screenshot demo theme and color

The debug-only screenshot entry point now accepts --es theme dark and --es color blue, yellow, or gray, so manual checks can show the fictional conversations in the dark theme and every accent palette. The home scenario now opens the Control center, which replaces the old Home page, and the conversations scenario opens Conversations directly. capture.sh keeps the light theme and green accent, and the screenshot guides describe the scenarios and the new options.

### Store listing preview storage text

The English and Traditional Chinese Play Store descriptions, the README pair, and the privacy policy now say that message previews are saved in the app’s private on-device storage by default and that Memory only is available instead.

### Styled dialog tests

NavigationPresentationTest now checks the styled Delete conversation? dialog by its Cancel and Delete buttons: both are present with equal widths, Cancel sits before Delete, Delete is red and not clipped, and Cancel closes the dialog. The backup selection check closes its dialog with the styled Cancel button.

### Swipe and long press tests

A new RowGesturesTest checks the swipe and long press defaults, that a long press offers every action except Off, which actions need enhancement and the Show actions fallback, the short-swipe buttons, and fallbacks for unknown values. A new SwipeDecisionsTest checks, off the device, when releasing a swipe runs its action, opens its buttons, or springs back, and how far a row may move. tools/test.sh compiles and runs both. The backup test checks that the gesture choices, short-swipe buttons, Undo, and each conversation's remembered mode round-trip in backup version 18, that version 17 files keep pins and use the defaults, and that invalid values are rejected. The navigation device test checks that every Conversations row sits in the swipe wrapper, rests in place, and offers Delete conversation and both swipe actions to screen readers; that long-press labels follow the choice, falling back to Show actions without enhancement; that short-swipe buttons follow the choices; that Undo hides a conversation, brings it back, and deletes it when it runs out; and that the actions sheet offers every action, with Notification mode and Mute only while enhancement is on. The notification device test checks swipe and timed muting, unmuting, turning enhancement off and on, and clearing one conversation's previews while keeping its settings. Screenshot demo mode keeps tried modes, enhancement, pins, and cleared conversations in memory. The delete sheet check follows the sheet's new cancel callback.

### Unused picker dialogs

Removed the unused show() picker dialogs from ThemeSettings, ColorSettings, and NotificationLayoutSettings, along with the Select theme, Select color, and Select notification layout strings that only they used. The Theme and Notification layout pages have their own controls, so nothing in the app called these dialogs.

## 1.2.0 (2026-12-06)

### 1.2.0 production release

Prepared the 1.2.0 production release with version code 21 and the 2026-12-06 release date. Updated the bilingual release documentation, the README current release, both Play Store full descriptions with the LINE call pop-ups and the muted chat preview tip, and docs/PRIVACY.md with the call details the app reads and the full-screen notification permission. Archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-21 (1.2.0). Renamed the screenshot set to docs/store-listing/screenshots/version-21 (1.2.0) and updated the English and Traditional Chinese README links. Recaptured the seven English (US) and Traditional Chinese (Taiwan) app screens on emulator-5554 from the release source with fictional data, so Home shows the LINE call switch and its Learn more summary, and copied the same captures to the HoleyCC website. Replaced the embedded app capture in all seven panels per locale of the six Play Store styles, cobalt-grid, emerald-panorama, feature-graphic-flow, lavender-glass, simple-ivory, and sunrise-paper, at each panel's exact original scale and position and only where the new capture differs, keeping each style's background, composition, frame, and copy.

### Call pop-up tests

Added CallRulesTest to tools/test.sh for recognizing LINE call notifications, telling a ringing call from one in progress, and deciding when the app pops up a call. Added the CallAlertTest device check to tools/build-notification-test.sh. It posts a fictional LINE call to verify the silent call channel, LINE’s buttons followed by Ignore and labeled in the app’s language even when LINE’s labels are in another language, that a sound added by the user repeats, no duplicate pop-up while LINE’s own pop-up is on, and clearing on answer, Ignore, and removal, and that only the Full-screen call screen choice adds a full-screen intent to the call screen and Android’s call style. Its fictional call matches the shape of a real LINE call recorded on a Galaxy S23: Decline before Answer, with both intents named in the call extras. CallRulesTest also checks how Answer and Decline are recognized for coloring and their left-to-right order on the call screen. Its -e fullscreen true option, with -e preview true, rings the fictional call with the call screen chosen, for checking the lock screen by hand. Documented how to run it in both READMEs.

## 1.1.0 (2026-12-05)

### 1.1.0 production release

Prepared the 1.1.0 production release with version code 20 and the 2026-12-05 release date. Updated the bilingual release documentation and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under releases/version-20 (1.1.0). Renamed the screenshot set to docs/store-listing/screenshots/version-20 (1.1.0) and updated the English and Traditional Chinese README links. Rebuilt and installed the current demo source on emulator-5554, captured and inspected seven fictional-data app screens per locale, and reset the demo app's settings before recapturing Settings so it shows the default 100-message limit instead of Unlimited. Replaced the embedded app capture in all seven panels per locale of the six Play Store styles, cobalt-grid, emerald-panorama, feature-graphic-flow, lavender-glass, simple-ivory, and sunrise-paper, keeping each style's background, composition, framing, and copy. The 01 panel subtitle in every style now reads On-device. Network only for stickers. in English and 全程裝置端處理，網路僅用於貼圖。 in Traditional Chinese instead of claiming no network access, redrawn in each style's original typeface, size, and color.

### Commit messages without hard wrapping

The coding-agent instructions in AGENTS.md, AGENTS.zh-TW.md, and CLAUDE.md now require Git commit messages, including suggested ones, to keep the subject and each body paragraph on one line instead of hard-wrapping them.

### Debug Demo Mode launcher icon

The debug build adds an orange Demo Mode launcher icon (示範模式 in Traditional Chinese) that opens demo mode on Conversations in the device language, so the fictional conversations can be browsed without ADB. Each tap starts demo mode again, and tapping the normal app icon leaves demo mode and shows real data. The SDK debug build now compiles debug-only resources; release and production builds have no Demo Mode icon. The screenshot guide describes the icon.

### Demo conversations across dates

Added five fictional demo conversations dated earlier today, yesterday, three days ago, two weeks ago, and last month, so screenshot and demo mode show every Smart date format. Demo mode now formats message times against its fixed reference time instead of the device clock, so today's demo messages show only the time. The fixture test now allows up to ten conversations and still requires every notification state.

### Device tests for redesigned pages

LanguageSettingsTest now changes the language through the Settings language choice only, since Permissions no longer has a Language card. NavigationPresentationTest checks the Settings value rows, the Permissions page without language options, the conversation preview introduction and title, the Open in LINE row, and floating scroll buttons that hide instead of fading when they cannot move. README.md and README.zh-TW.md describe the new page headers, Settings rows, Theme and layout names, scroll buttons, and test scope.

### HoleyCC website updates after changes

The coding-agent instructions in AGENTS.md and AGENTS.zh-TW.md now require each change to be reflected on the Notification Enhancer for LINE pages of the HoleyCC website, in the sibling ../HoleyCC repository, when it affects what they describe, including copying the app update history there after a release.

### Network rule in agent instructions

The coding-agent instructions in AGENTS.md and AGENTS.zh-TW.md now say that the INTERNET permission exists only for the optional Sticker images download from LINE's sticker server, and that other network use, analytics, or third-party runtime libraries still need an explicit user request.

### Network use documentation

The privacy document has a new Sticker images and network use section and lists the INTERNET permission, and the security and contributing documents now describe network access limited to the optional Sticker images download instead of no network access. Both Play Store full descriptions list the optional sticker images and no longer say that the app has no internet permission.

### Release archive directory

Moved the release archives and their bilingual release READMEs from build/outputs to a new Git-ignored releases directory, so signed Play bundles and R8 mappings, which cannot be rebuilt, are no longer kept in the disposable build output. Each release now goes in releases/version-VERSION_CODE (VERSION_NAME). Debug and test APKs stay in build/outputs. Updated the archive path and the rule against deleting release archives in AGENTS.md and AGENTS.zh-TW.md, and the archive location in the READMEs.

### Sticker address tests

The local test suite now checks which sticker image addresses the app accepts: only HTTPS addresses on LINE’s content domain, on the default port, without user information, spaces, or non-ASCII characters, and within the length limit. The SDK build script now fills in the application ID in the manifest, so the sticker image provider gets a separate authority in the debug build.

### Update history display tests

The local update history tests also check how the in-app timeline is arranged: an upcoming version appears only in debug builds, only the upcoming version and the newest release start expanded, and alpha versions are recognized as closed-testing builds.

## 1.0.0 (2026-11-28)

### 1.0.0 production release

Prepared the first production release, 1.0.0, with version code 18 and the 2026-11-23 release date. Updated the bilingual release documentation and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under build/outputs/version-18 (1.0.0). Screenshots were not regenerated for this release. After Google Play flagged the listing under its Impersonation policy, rebuilt 1.0.0 as version code 19 with the 2026-11-28 release date for production, merged the former 1.0.1 entries into this version, and archived it under build/outputs/version-19 (1.0.0).

### App name in documentation

Google Play flagged the store listing under its Impersonation policy because the previous name could suggest an unauthorized use of LINE's trademark. Renamed the app from LINE Notification Enhancer to Notification Enhancer for LINE in the English and Traditional Chinese READMEs, the agent instructions, the contributing, privacy, and security documents, the English Play Store description, and the Gradle root project name. Removed tools/render-doc-screenshots.py, an unused illustration renderer that no longer ran because it referred to strings the app no longer has; the emulator capture workflow replaced it. Renamed it from LINE 通知強化工具 to 通知強化 for LINE in the Traditional Chinese Play Store description, set the Traditional Chinese name off with 「」 in that description, and added title.txt files with the new English and Traditional Chinese store titles. Both store descriptions now describe the adjustable message limit (100 by default, 1 to 500, or Unlimited) and note that previews are lost when the app process stops only by default. Changed the official website path from holey.cc/Tools/LineNotificationEnhancer to holey.cc/Tools/NotificationEnhancerForLINE in the app strings and the privacy document. The repository directory and package name are unchanged.

### Build directory layout

Organized the local build directory by purpose. tools/build-debug.sh, tools/build-notification-test.sh, and tools/test.sh now write intermediate files to build/intermediates/app, build/intermediates/notification-test, and build/intermediates/tests, and the development signing key now lives at build/signing/debug.jks. Signing keys are kept under build/signing, local tools such as bundletool under build/tools, and APKs and release archives remain in build/outputs. Updated the debug-key path in both READMEs.

### Icon layout sources and tests

Added the SVG sources for the Notification stack, Bell inbox, and Organizer layouts in tools/app-icon-redesign and tools/generate-redesign-icons.py, which renders their eight launcher colors and five notification densities. Extended the backup, app icon, navigation, and notification icon tests to the new layouts. The app icon flow and navigation tests now check immediate apply instead of the removed Save and unsaved-changes flow, and the unused save icon drawable was removed. NotificationIconTest now sets its own notification auto-clear time and restores it afterwards, so its expiry check no longer depends on the device's saved setting.

### Merged release archive and screenshot directories

Merged the closed testing, open testing, and production release archive directories into one layout under build/outputs/version-VERSION_CODE (VERSION_NAME), such as build/outputs/version-17 (alpha 1.16), because version codes are unique across all Play tracks. Updated AGENTS.md and AGENTS.zh-TW.md with the new archive path and the rule to record each release's track in the build/outputs README files, and moved the existing version 1 through 17 archives to the new directory names. Merged the track-specific screenshot directories the same way: the current app and Play Store screenshots moved from docs/store-listing/screenshots/closed-testing/alpha to docs/store-listing/screenshots/version-17 (alpha 1.16), the README screenshot links point to the new path, and a screenshot refresh now renames that directory to the release it was captured from.

### Privacy document permissions

docs/PRIVACY.md now lists the notification, battery optimization exemption, and screen capture detection permissions with what each one does, and describes the adjustable message limit instead of a fixed 100 previews per conversation.

### README updates

The English and Traditional Chinese READMEs now document Message limit and the Duplicate message filter, the Conversation settings page options, the renamed Notifications card in Settings, the settings included in app-setting backups, and the current v13 backup format.

### Screenshot refresh for 1.0.0 (19)

Renamed the screenshot set to docs/store-listing/screenshots/version-19 (1.0.0) and updated the English and Traditional Chinese README links. Rebuilt and installed the current demo source only on emulator-5554, captured and inspected seven fictional-data app screens per locale, and refreshed all seven panels per locale in each of the six existing Play Store styles: cobalt-grid, emerald-panorama, feature-graphic-flow, lavender-glass, simple-ivory, and sunrise-paper. Refreshed the complete screenshot set again after the app rename so the app captures use Notification Enhancer for LINE and NOTIFICATION ENHANCER / LINE in English, and 通知強化 for LINE and 通知強化 / LINE in Traditional Chinese. Preserved each style's source panorama, composition, framing, and bilingual feature copy; replaced only its embedded app captures. Restored the Home guidance about disabling original LINE pop-ups and kept Unlimited off in both Settings captures. Recaptured App icon in both locales after its Save button was removed and replaced the capture in the 07 panel of every store style. Recaptured Conversations in both locales in compact view to show all five chats and their 1, 3, 7, 12, and 100 message counts.

### Signing key location

Moved the debug key, the Play upload key, and its credentials from the disposable build/signing directory to the ignored .signing directory, matching the other projects. The build scripts now create and use .signing/debug.jks, and the READMEs and agent instructions document the new location. The keys themselves are unchanged, so the upload certificate fingerprint is the same.

### Timestamp style tests

The local test script now compiles the platform-independent date and time format identifiers so backup tests can validate the new setting.

### Unified release build instructions

Merged the closed testing, open testing, and production release build sections of AGENTS.md and AGENTS.zh-TW.md into one release builds section that applies to every Google Play track. Agents now confirm the Play track together with the version name and version code before preparing a release.

### Unused icon cleanup

Removed the unused history-clock and sort drawables after their last references were replaced.

### Varied demo message counts

Demo conversations now contain 1, 3, 7, 12, and 100 fictional messages, so screenshots and manual checks cover one-, two-, and three-digit message counts up to the per-conversation limit.

## alpha 1.16 (2026-11-23)

### Alpha 1.16 release

Prepared alpha 1.16 with version code 17 and the 2026-11-23 release date. Updated the bilingual release documentation, refreshed all fourteen fictional-message emulator screenshots and the bilingual finished Play Store panels from the same revision, and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under build/outputs/closed-testing/alpha/version-17.

### Commit attribution rule

Added a CLAUDE.md rule that forbids Co-Authored-By trailers and other AI attribution lines in commit messages and pull request descriptions, including suggested commit messages.

### MIT License and README documentation links

Added the MIT License, a license badge and License section to both READMEs, and README links to the contributor, privacy, and security documents. Documented the `--scenarios`, `--keep-emulator`, and `--timeout` screenshot capture options.

### Release build types

Renamed the alpha release instructions to closed testing release builds and added open testing and production release build sections with the same rules and their own directories. Closed testing artifacts are now archived under build/outputs/closed-testing/alpha/version-VERSION_CODE, while open testing and production artifacts use build/outputs/TYPE/version-VERSION_CODE. Moved the existing app and Play Store screenshots to docs/store-listing/screenshots/closed-testing/alpha and updated the README screenshot links. Added AGENTS.zh-TW.md as a Traditional Chinese translation of the coding-agent instructions and required both files to stay aligned.

### Repository policy documents

Rewrote docs/CONTRIBUTING.md, docs/PRIVACY.md, and docs/SECURITY.md for LINE Notification Enhancer, replacing text carried over from an unrelated desktop project. The contributing guide now lists the Android build requirements, the test, build, and demo-reinstall checks, and the on-device, fictional-data, bilingual, and history rules. The privacy document describes notification access, on-device storage, data kept by Android, user controls, and the official policy link. The security policy describes supported versions, private email reporting, and the app's security boundaries.

### Screenshot guide merge

Merged the screenshot workflow reference and the separate environment setup guide in docs/store-listing/screenshots into one README.md with a README.zh-TW.md translation, removed README.en-US.md and the duplicated capture instructions, and pointed the Traditional Chinese root README at the Traditional Chinese guide. The verification sequence now checks the PNG files in the en-US and zh-TW subdirectories where the capture tool writes them.

### Store listing links file removal

Removed docs/store-listing/privacy, which only listed the website and privacy policy URLs. The privacy policy URL remains in docs/PRIVACY.md and the app strings.

## alpha 1.15 (2026-11-17)

### Alpha 1.15 release

Prepared alpha 1.15 with version code 16 and the 2026-11-17 release date. Updated the bilingual release documentation and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under build/outputs/alpha/version-16. Screenshots were not regenerated for this release.

## alpha 1.14 (2026-11-17)

### Alpha 1.14 release

Prepared alpha 1.14 with version code 15 and the 2026-11-17 release date. Updated the bilingual release documentation and archived the signed Play upload bundle, R8 mapping, lint results, and verification records under build/outputs/alpha/version-15. Screenshots were not regenerated for this release.

### Generated screenshot rendering fixes

Fixed missing digits and separators in the Traditional Chinese store-screenshot eyebrows by rendering mixed-script labels with appropriate Latin and CJK fonts. Replaced the clipped opaque phone shadow with a soft full-canvas shadow so generated panels no longer show a black block beside the app capture.

### Optional screenshot regeneration

Updated the alpha release instructions so coding agents ask the user whether to regenerate the emulator and Play Store screenshots after each release build, leave every screenshot unchanged when the user declines, and note in the release report that screenshots were not regenerated.

### README redesign

Redesigned both language versions of the project README with an Android compatibility badge, a clearer product introduction, feature highlights, and a concise explanation of the notification flow. Removed the ASD-STE100 convention and glossary, moved maintenance details beside the build documentation, and corrected the emulator screenshot links.

### Screenshot directory and style instructions

Updated the alpha release instructions so refreshed English and Traditional Chinese app screenshots are stored under docs/store-listing/screenshots/app, while each finished Play Store treatment is maintained in a descriptive style-name folder under docs/store-listing/screenshots/store with aligned bilingual panels, concise feature-led copy, and framed current app captures. Moved the existing design into emerald-panorama and added five alternatives: the warm paper-cut sunrise-paper, restrained simple-ivory, architectural cobalt-grid, soft lavender-glass, and feature-graphic-flow style derived from the store feature graphic's organic mint and emerald visual language.

## alpha 1.13 (2026-11-17)

### Alpha 1.13 release

Prepared alpha 1.13 with version code 14 and the 2026-11-17 release date. Updated the bilingual release documentation and all fourteen fictional-message emulator screenshots, and archived the signed Play bundle with its matching R8 mapping and verification files.

### Modern store screenshot design

Created a bilingual Play Store screenshot concept with a continuous emerald technology panorama, concise feature-led copy, and framed real app captures across all seven English and Traditional Chinese panels.

### Screenshot setting test coverage

The navigation presentation test now checks that Settings shows the Allow screenshots and Show a hint after screenshots switches and that both stay enabled during demo screenshot sessions.

## alpha 1.12 (2026-11-13)

### Alpha 1.12 release

Prepared alpha 1.12 with version code 13 and the 2026-11-13 release date. Updated the bilingual release documentation and all fourteen fictional-message emulator screenshots, and archived the signed Play bundle with its matching R8 mapping and verification files.

### Conversation settings documentation

Updated both README guides with the Conversations title settings icon, the separate settings page, the shared floating-button switch, and the new locations of preview clearing and per-chat reset controls.

## alpha 1.11 (2026-11-13)

### Alpha 1.11 release

Prepared alpha 1.11 with version code 12 and the 2026-11-13 release date. Updated the bilingual release documentation and all fourteen fictional-message emulator screenshots, and archived the signed Play bundle with its matching R8 mapping and verification files.

### Gradle version documentation

Updated the English and Traditional Chinese README build requirements to accept Gradle 9.4.1 or later, noting that the alpha 1.11 release build was verified with Gradle 9.8.2.

## alpha 1.10 (2026-11-13)

### Alpha 1.10 release

Prepared alpha 1.10 with version code 11 and the 2026-11-13 release date. Updated the bilingual release documentation and fictional-message emulator screenshots, and archived the signed Play bundle with its matching R8 mapping and verification files.

### Release commit message instructions

Added coding-agent instructions to provide a commit message matching the previous release style after each alpha release and, when AGENTS.md changes, to provide separate commit messages for the release changes and the agent-instruction change with its project-history entry.

## alpha 1.9 (2026-11-12)

### Alpha 1.9 release

Prepared alpha 1.9 with version code 10 and the 2026-11-12 release date. Updated the bilingual release documentation and all fourteen fictional-message emulator screenshots, and archived the signed Play bundle with its matching R8 mapping and verification files.

### Alpha release screenshot refresh

Added a required step after every alpha release build to refresh and inspect all English and Traditional Chinese screenshots on the virtual device with fictional messages from the same source revision, and record the refresh in project history before completing the release.

### Virtual-device verification workflow

Added repository instructions to rebuild and reinstall the demo app on the virtual device after each change and verify affected screens with local fictional messages.

## alpha 1.8 (2026-11-12)

### Alpha 1.8 release

Prepared alpha 1.8 with version code 9 and the 2026-11-12 release date. Refreshed all fourteen bilingual emulator screenshots and archived the signed Play bundle with its matching release verification files.

### Release build instructions

Added coding-agent rules to confirm the user-supplied alpha version name and version code, archive release artifacts under the version-code directory in build/outputs/alpha, sign and verify every upload-ready AAB with the existing Play upload identity, and report completed releases with the exact locale-tagged zh-TW and en-US version-information template.

## alpha 1.7 (2026-11-11)

### Alpha 1.7 release archive

Archived the signed alpha 1.7 Play bundle for version code 8 with its matching R8 mapping and clean release-lint report under build/outputs/alpha/version-8. The bundle uses the same Play upload certificate as alpha 1.6.

## alpha 1.6 (2026-11-10)

### Alpha 1.6 release preparation

Prepared alpha 1.6 with version code 7 and the 2026-11-10 release date. Archived the signed Play upload bundle with its matching R8 mapping, manifest, validation results, and checksums.

### Conversation documentation and screenshots

Updated the bilingual README instructions for conversation sorting, Compact and Detailed views, mode icons, language-switch verification, and release builds. Replaced broken illustration links with the real emulator screenshot folders and refreshed all fourteen English and Traditional Chinese screenshots for alpha 1.6.

### Conversation preview notification states

The fictional conversation preview now shows pop-up notifications for Weekend Walk and Alex Chen, notifications without pop-ups for Baking Club, muted notifications for Leo Lin, and enhancement off for City Hiking Club. Detailed labels, compact-view icons, and conversation details use the same demo states without changing saved notification settings. Fixture checks cover all four states and consistent identities across both languages.

### Language switch regression coverage

Added device tests that click the language options on Settings and Permissions, check that page recreation settles without reverting the selection, and verify English, Traditional Chinese, and system-language previews with localized fake messages and unchanged saved language settings.

## alpha 1.5 (2026-11-09)

### App icon order tooling

Aligned app_icon_1 through app_icon_6 and their picker IDs with the requested design order. Archived retired resources under legacy names, updated exporters, source references, and bilingual icon lists, and extended device checks to verify numeric labels, artwork, display order, and saved-choice compatibility.

### App icon variant tooling and coverage

Added reproducible color and notification asset exports for the three badge variants. Extended backup round-trip and device icon checks to cover the new layouts while retaining retired launcher cleanup, and updated both README icon lists.

### Screenshot refresh

Refreshed all fourteen English and Traditional Chinese store-listing screenshots from the current debug app on an Android emulator using the existing fictional demo scenarios.

### Store app icon repair

Updated the store-listing app icon to match the repaired green app icon 1, closing the gap at the lower-left edge of the circle around the plus.

## alpha 1.4 (2026-11-03)

### Android emulator installer

Expanded the standalone Android emulator installer with embedded color-aware logging, a device-first flow with dynamically discovered virtual-device profile and API-version menus, automatic installation of the selected Google APIs x86_64 system image, and a validated virtual-device name prompt with a generated default whose first character is uppercase. System-image discovery supports both current slash-separated Android CLI package IDs and legacy semicolon-separated SDK Manager IDs, including dotted API versions.

### Backup compatibility documentation

Corrected both README files to state that backup formats v1 through v9 remain readable by the current v10 decoder.

### Gradle installation script

Updated the standalone local Gradle installer to install the project's required Gradle 9.4.1 release instead of an unpinned latest release. The script now embeds the shared color-aware logging block, checks prerequisites, verifies the downloaded checksum in an isolated temporary directory, preserves valid existing installations, rejects incomplete ones, and updates the stable local Gradle symlink.

### Gradle path discovery

Documented the local Gradle installation directory for coding agents. Agents now check ~/.local/opt for a Gradle executable that matches the version required by README.md when Gradle is not available on PATH.

### Store retention description

Updated both store descriptions to state that preview auto-clear defaults to Never, offers 1, 3, 7, and 30-day choices, and loses previews when the app process stops.

## alpha 1.3 (2026-11-02)

### Agent instruction formatting

Removed hard line wrapping from AGENTS.md and CLAUDE.md. Shared formatting instructions now require one source line per prose paragraph or list item in these files as well as README files.

### Android regression coverage

Expanded the device regression test APK to run across the app's full Android 8+ support range while preserving the Android 11+ checks where required.

### App and project history separation

Restricted the update-history files bundled with the app to installed-app changes. Moved repository, tooling, documentation-maintenance, test-infrastructure, and coding-agent notes into a separate bilingual project history, and updated repository guidance and tests to enforce the boundary.

### Auto-clear documentation and screenshots

Updated the bilingual project documentation for the independent preview and notification auto-clear settings. Regenerated and visually inspected all fourteen bilingual emulator screenshots so the Settings captures show the new controls.

### Coding agent instructions

Added shared repository instructions for Codex and Claude Code. The instructions now route installed-app changes to the bilingual app history and repository-only changes to this bilingual project history.

### Debug build reliability

Debug builds now expose demo conversations and locales only while screenshot mode is active, preventing expired fixtures from causing rapid refreshes or hiding test data. Launcher icon aliases resolve correctly when the debug application ID has a suffix, theme tests exercise the inline controls shown to users, and the icon description break strategy remains compatible with Android 8 while keeping release lint warning-free.

### Documentation folders

Organized update history under docs/update-history, with app and project subfolders, while keeping the store listing in docs/store-listing. Updated documentation links, coding agent instructions, history tests, both build paths, and screenshot capture paths for the new locations.

### Gradle installation guide

Added a local guide for installing Gradle 8.13, configuring the Android build environment, generating the project wrapper, running lint, and resolving common setup errors.

### Gradle lint cleanup

Resolved all errors and warnings in the saved Gradle lint report. Predictive-back handling retains the existing platform callback while documenting the compatibility override for lint, API-specific theme attributes now use version-qualified resources, backup exclusions cover old and new Android versions, preference migration writes asynchronously, quantity-sensitive text uses plurals, and obsolete strings and images were removed. Navigation tests now verify theme and color controls directly instead of retaining test-only strings.

### Gradle lint report

Saved the complete current release-lint report under the ignored tmp folder for local review, including all seven errors and twenty-eight warnings.

### Gradle toolchain compatibility

Upgraded to Android Gradle Plugin 9.2.1 and Gradle 9.4.1 so Gradle understands the current Android SDK XML metadata. Removed the obsolete experimental resource-shrinking opt-in because AGP 9 enables the optimized pipeline by default, updated the assets source-set DSL, documented the intentional Android 36.1 target until API 37 behavior is device-tested, and aligned the build guides with the new toolchain.

### Ignore full build directories

Removed Git ignore exceptions for the release-output guides. The entire build directory and module build directories are now ignored, including all files and subdirectories.

### Ignore private files

Added Git ignore rules for environment files, local signing configuration, PEM and PKCS#12 key files, and exported .lne backups that can contain conversation names and messages.

### Local development build

Local testing build based on alpha 1.2. The alpha 1.2 upload bundle is archived separately.

### Project risk review

Saved the current read-only project review findings under the ignored tmp folder, including Android compatibility, notification lifetime, launcher migration, release configuration, privacy, and documented identity risks.

### README formatting

Removed hard line wrapping from README paragraphs while preserving Markdown structure and code blocks. Shared coding agent instructions now require README prose to stay on one source line per paragraph.
