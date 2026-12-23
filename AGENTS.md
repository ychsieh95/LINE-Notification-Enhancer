# Repository instructions for coding agents

These instructions apply to the entire repository. Codex reads this file directly; Claude Code imports it through `CLAUDE.md`. [繁體中文（台灣）](AGENTS.zh-TW.md) is a translation of this file; `AGENTS.md` takes precedence if they differ.

## Project context

- Notification Enhancer for LINE is an Android app written in Java. App source and resources are in `app/src/main/`; local tests are in `tests/`.
- Read `README.md` for build and feature details. Keep English and Traditional Chinese (Taiwan) documentation and interface text consistent when changing them.
- Do not hard-wrap prose in any README file, `AGENTS.md`, `AGENTS.zh-TW.md`, or `CLAUDE.md`. Keep each paragraph on one source line, regardless of length. Preserve Markdown structure, including separate headings, list items, table rows, blank lines, and code-block formatting.
- Preserve on-device processing. The `INTERNET` permission exists only for the optional Sticker images download from LINE's sticker server and for messages the person sends from Report or suggest to the HoleyCC contact API (`https://holey.cc/api/NotificationEnhancerForLINE/Contact`); do not add other network use, analytics, or third-party runtime libraries without an explicit user request. The Google Play Billing Library (`com.android.billingclient:billing`) is the only third-party runtime library, used only for Support development in Control center; keep its use there. The standalone build script compiles `app/src/standalone/java/.../ContributionBilling.java` without the library in place of the Google Play version in `app/src/main/java`, so keep the two classes' members in step.
- Keep changes focused and preserve existing user work. Do not edit generated build output or signing keys as source files.
- When changing `AGENTS.md`, update `AGENTS.zh-TW.md` in the same change so both files keep the same sections, rules, and paths.

## Required history for every change

- Every task that changes repository files must record each change in the appropriate bilingual history pair before the task is complete.
- Record changes that affect the installed app in `docs/update-history/app/README.en-US.md` and `docs/update-history/app/README.zh-TW.md`. These files are bundled and rendered in the app, so do not add repository maintenance, tooling, test infrastructure, documentation-only work, or coding-agent instructions to them.
- Record repository maintenance, tooling, test infrastructure, documentation-only work, and coding-agent instructions in `docs/update-history/project/README.en-US.md` and `docs/update-history/project/README.zh-TW.md`. If a task includes both app and project changes, update both bilingual pairs with their respective details.
- Describe each distinct change clearly. Related edits can share one entry; do not create a separate entry for every file or for the history edit itself.
- Add entries to the existing upcoming version group. If none exists, create one upcoming version group above the released versions, following the repository's version naming. Use `Unreleased` in English and `未發行` in Traditional Chinese.
- Use `## VERSION (DATE)` for version groups and `### Change title` for entries. Entry bodies in the app history must be plain-text paragraphs because the app renders those files.
- Sort entries alphabetically by English title within each version. Mirror that entry order in Traditional Chinese. Keep versions, dates, and changes aligned between both files.
- Preserve released history. Do not bump `version.properties` merely to record a development change. When preparing a release, keep the released history heading consistent with its `versionName` and `releaseDate`.
- Only the app-history pair is bundled into the app. Rebuild and reinstall when verifying changes to the installed timeline.

## Verification and completion

- Gradle installations are stored under `~/.local/opt/`. If `gradle` is not on `PATH`, use `~/.local/opt/gradle-VERSION/bin/gradle`, with `VERSION` set to the Gradle version required by `README.md`.
- Run `bash tools/test.sh` after changes to either history pair or tested Java logic. It checks bilingual history structure, separation, alphabetical ordering, and release metadata as well as the core storage and backup tests.
- For Android source or resource changes, also run `bash tools/build-debug.sh` when the local SDK is available. The repository has no Gradle wrapper; consult `README.md` for the supported Gradle workflow and environment settings.
- After each change, rebuild and reinstall the demo app on the virtual device, then verify the affected screen with fictional messages. Use `bash tools/rebuild-and-reinstall.sh --mode demo -s EMULATOR_SERIAL` and the debug-only screenshot/demo scenarios; keep verification data fictional and local. Report any device or tooling limitation that prevents completion.
- After each change, update the Notification Enhancer for LINE pages on the HoleyCC website, in the sibling repository `../HoleyCC`, wherever the change affects what they describe. These are the pages in `Pages/Tools/NotificationEnhancerForLINE/` (overview, Customize, update history, privacy, and contact), the project card in `Pages/Projects.cshtml`, and the assets in `wwwroot/images/applications/line-notification-enhancer/` and `files/applications/line-notification-enhancer/`. Keep the English and Traditional Chinese pages consistent with the app's current features, settings, labels, and privacy behavior, and mark features that are not yet released with the version that introduces them. After a release, and after the user confirms publishing, run `bash tools/sync-history.sh`, which copies the app-history pair to `files/applications/line-notification-enhancer/update-history.en-us.md` and `update-history.zh-tw.md` and uploads both files to holey.cc; use `-n` to only check and compare. Follow the HoleyCC repository's own instructions, record the website change in its update history, and run `dotnet build` there. If the change does not affect the website, say so in the report.
- Before finishing, check that every change is represented in the appropriate bilingual history pair. Report what changed, which checks passed, and any checks that could not run.

## Git commits

- Do not hard-wrap Git commit messages, including messages you only suggest for the user to commit. Keep the subject on one line and each body paragraph on one line, regardless of length, and separate paragraphs with a blank line.

## Publishing to GitHub

- The GitHub repository is `https://github.com/ychsieh95/LINE-Notification-Enhancer`, configured as the `github` remote. It must never show the local development history or its commit messages. Only the local `public` branch, which shares no history with the development branches, is published there, as `main`.
- Never push `main`, a `release-*` branch, any other development branch, or a tag pointing to a development commit to `github`. Never use `git push --all`, `git push --mirror`, or `git push --tags` with it, or the VS Code Publish Branch command on a development branch. Never merge or rebase between `public` and a development branch.
- Push only when the user asks. First commit the work on the development branch, then from that branch add its current files to `public` as one new commit, without switching branches: `git branch -f public "$(git commit-tree 'HEAD^{tree}' -p public -m "MESSAGE")"`. `MESSAGE` is public, so describe only the published result.
- Always keep `-p public` when updating, so the new commit follows the published history. Without it, `public` becomes a new unrelated history and GitHub rejects the push. If that happens, do not force-push: run `git fetch github`, reset the branch with `git branch -f public github/main`, and create the commit again with `-p public`.
- For a release, use `Release VERSION_NAME (VERSION_CODE): SUMMARY` as `MESSAGE`, for example `Release 1.2.8 (29): SUMMARY`. Only committed files are published, so check `git status` first. Everything tracked becomes public, including `docs/update-history/project/`, `AGENTS.md`, and `CLAUDE.md`, and it stays in the public history even if removed later. Before pushing, review the new and changed files, including logs and screenshots, for secrets, personal information, and real messages.
- Before pushing, run `git log --oneline public` to confirm that only public commits are listed, and `git diff HEAD public` to confirm that the files match. Then run `git push github`, and never force-push unless the user explicitly asks.
- Pushing a `versionName` that has no GitHub release yet makes `.github/workflows/release.yml` publish a signed APK under the tag `vVERSION`, which GitHub creates on the public commit. Before pushing a release, preview its description with `python3 tools/release-notes.py VERSION`, and tell the user that the push publishes a release. Afterwards, check that the workflow passed and that the APK is attached.
- The GitHub APK is signed with `.signing/github-release.jks`, never with the Play upload key. Never replace that key, because installed copies could no longer update. The workflow reads it from the repository secrets `RELEASE_KEYSTORE_BASE64` and `RELEASE_KEYSTORE_PASSWORD`.
- In a new clone of the development repository, set up the remote with `git remote add github https://github.com/ychsieh95/LINE-Notification-Enhancer.git` and `git config remote.github.push refs/heads/public:refs/heads/main`, so that `git push github` publishes only `public`. If `public` is missing there, restore it with `git fetch github` and `git branch --no-track public github/main`.

## Release builds

- These rules apply to every Google Play track: closed testing (currently the `alpha` testing group), open testing, and production.
- Before preparing a release, use the Play track, release version name, and version code supplied by the user. If any of these values is missing or ambiguous, ask the user to provide or confirm it before changing release metadata or building artifacts.
- Archive release artifacts under `releases/version-VERSION_CODE (VERSION_NAME)/`, where `VERSION_CODE` is the confirmed numeric Android version code and `VERSION_NAME` is the confirmed version name, for example `releases/version-17 (alpha 1.16)/`. The `releases/` directory is ignored by Git and kept outside the disposable `build/` output, so never move or delete release archives when cleaning build output. All tracks share this directory layout because version codes are unique across all Play tracks; record the track in the matching track section of `releases/README.en-US.md` and `releases/README.zh-TW.md`.
- Keep every release build. Never delete, rename, move, or overwrite an earlier `releases/version-*` directory or its files, including when rebuilding, re-signing, or cleaning up; only the new release's directory may change. Every version keeps both its release build archive and its screenshot set.
- The Android App Bundle (`.aab`) for upload must be signed with the existing Play upload key, stored with its credentials in the ignored `.signing/` directory. Never store signing keys or credentials under `build/` or `releases/`. Never present an unsigned bundle as upload-ready. Verify the final archived bundle signature and confirm that its signing-certificate fingerprint matches the previous accepted Play upload bundle.
- After every release build, ask the user whether to regenerate the screenshots for this release. Do not refresh or modify any screenshots unless the user confirms. If the user declines, leave all screenshot files unchanged and note in the release report that screenshots were not regenerated.
- If the user confirms, first copy the most recent `docs/store-listing/screenshots/version-*` directory to a new `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/` directory for this release, so each release keeps its own screenshot set named after the release it was captured from, and update the screenshot links in `README.md` and `README.zh-TW.md`. Then refresh all English (US) and Traditional Chinese (Taiwan) screenshots from the same source revision on the virtual device using fictional messages. Run `bash docs/store-listing/screenshots/capture.sh --serial EMULATOR_SERIAL --no-start --locale all --output "docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/app"` to update `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/app/en-US/` and `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/app/zh-TW/`, inspect the captured images, and record the refresh in the bilingual project history before reporting the release complete.
- Keep every release's screenshot set. Never delete, rename, move, or overwrite an earlier `docs/store-listing/screenshots/version-*` directory or its files, including when regenerating screenshots or cleaning up; only the new release's directory may change.
- When regenerating screenshots, also update the finished English (US) and Traditional Chinese (Taiwan) Play Store screenshots under `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/store/`. Keep each complete visual treatment in a descriptive style-name subdirectory, with its own `en-US/`, `zh-TW/`, and `source/` directories; do not overwrite one style with another. Preserve each style consistently across all seven panels and both locales, use concise feature-led copy and framed current app captures, keep the panel composition, visual progression, and translated meaning aligned between locales, and inspect every finished image before reporting the release complete.
- After completing a release, provide a Git commit message that follows the style of previous release commits. If the release changes include `AGENTS.md`, provide two commit messages: one for all release changes except `AGENTS.md` and its corresponding project-history entry, and one for `AGENTS.md` with that history entry.
- Use this exact version-information format when reporting a completed release:

```php-template
<zh-TW>
在此輸入或貼上 zh-TW 的版本資訊
</zh-TW>
<en-US>
在此輸入或貼上 en-US 的版本資訊
</en-US>
```
