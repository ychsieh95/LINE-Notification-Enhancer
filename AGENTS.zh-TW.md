# 程式開發代理的儲存庫指示

[English (US)](AGENTS.md)

這些指示適用於整個儲存庫。此檔案是 `AGENTS.md` 的繁體中文（台灣）翻譯；Codex 直接讀取 `AGENTS.md`，Claude Code 則透過 `CLAUDE.md` 匯入 `AGENTS.md`。兩者內容不一致時，以 `AGENTS.md` 為準。

## 專案背景

- Notification Enhancer for LINE 是以 Java 撰寫的 Android 應用程式。應用程式原始碼與資源位於 `app/src/main/`；本機測試位於 `tests/`。
- 建置與功能細節請參閱 `README.md`。變更英文與繁體中文（台灣）文件及介面文字時，請保持兩者一致。
- 不得在任何 README 檔案、`AGENTS.md`、`AGENTS.zh-TW.md` 或 `CLAUDE.md` 中對文字段落強制換行。無論長度為何，每個段落都應保持在單一原始碼行。保留 Markdown 結構，包括獨立的標題、清單項目、表格列、空白行及程式碼區塊格式。
- 保留裝置端處理。`INTERNET` 權限僅供選用的「貼圖圖片」從 LINE 的貼圖伺服器下載圖片，以及使用者從「問題回報或建議」傳送訊息至 HoleyCC 聯絡 API（`https://holey.cc/api/NotificationEnhancerForLINE/Contact`）；未經使用者明確要求，不得加入其他網路用途、分析功能或第三方執行階段程式庫。Google Play 帳款服務程式庫（`com.android.billingclient:billing`）是唯一的第三方執行階段程式庫，僅用於「控制中心」中的「贊助開發」；請將其用途限於此處。獨立建置指令稿會以不含此程式庫的 `app/src/standalone/java/.../ContributionBilling.java` 取代 `app/src/main/java` 中的 Google Play 版本進行編譯，因此請讓兩個類別的成員保持一致。
- 讓變更保持聚焦，並保留使用者既有的工作。不得將產生的建置輸出或簽署金鑰當作原始檔案編輯。
- 變更 `AGENTS.md` 時，請同步更新 `AGENTS.zh-TW.md`，使兩個檔案的章節、規則與路徑保持一致。

## 每項變更必須記錄的歷程

- 每項變更儲存庫檔案的工作，都必須在完成前將每項變更記錄到適當的雙語記錄檔組。
- 影響已安裝應用程式的變更，請記錄在 `docs/update-history/app/README.en-US.md` 與 `docs/update-history/app/README.zh-TW.md`。這些檔案會封裝並呈現在應用程式中，因此不得加入儲存庫維護、工具、測試基礎設施、純文件工作或程式開發代理指示。
- 儲存庫維護、工具、測試基礎設施、純文件工作及程式開發代理指示，請記錄在 `docs/update-history/project/README.en-US.md` 與 `docs/update-history/project/README.zh-TW.md`。若工作同時包含應用程式與專案變更，請以各自的細節更新兩組雙語記錄檔。
- 清楚描述每項不同的變更。相關的編輯可共用一個項目；不要為每個檔案或記錄檔本身的編輯建立個別項目。
- 將項目加入既有的即將發行版本群組。若不存在，請依照儲存庫的版本命名方式，在已發行版本上方建立一個即將發行版本群組。英文使用 `Unreleased`，繁體中文使用 `未發行`。
- 版本群組使用 `## VERSION (DATE)`，項目使用 `### Change title`。由於應用程式會呈現應用程式記錄檔，其中的項目內文必須是純文字段落。
- 在每個版本中，依英文標題的字母順序排列項目，並在繁體中文中沿用相同的項目順序。兩個檔案的版本、日期與變更內容必須保持一致。
- 保留已發行的記錄。不要只為了記錄開發中的變更而調升 `version.properties`。準備發行時，已發行記錄的標題必須與其 `versionName` 及 `releaseDate` 一致。
- 只有應用程式記錄檔組會封裝至應用程式。驗證已安裝時間軸的變更時，請重新建置並重新安裝。

## 驗證與完成

- Gradle 安裝於 `~/.local/opt/`。若 `PATH` 中沒有 `gradle`，請使用 `~/.local/opt/gradle-VERSION/bin/gradle`，並將 `VERSION` 設為 `README.md` 要求的 Gradle 版本。
- 變更任一記錄檔組或受測試的 Java 邏輯後，請執行 `bash tools/test.sh`。它會檢查雙語記錄的結構、分離、字母排序與發行中繼資料，以及核心儲存與備份測試。
- 變更 Android 原始碼或資源時，若本機 SDK 可用，也請執行 `bash tools/build-debug.sh`。儲存庫沒有 Gradle Wrapper；支援的 Gradle 工作流程與環境設定請參閱 `README.md`。
- 每次變更後，請在虛擬裝置上重新建置並重新安裝示範應用程式，然後以虛構訊息驗證受影響的畫面。使用 `bash tools/rebuild-and-reinstall.sh --mode demo -s EMULATOR_SERIAL` 及僅限偵錯版的螢幕截圖／示範情境；驗證資料必須保持虛構且僅存於本機。若裝置或工具限制導致無法完成，請回報。
- 每次變更後，若變更影響 HoleyCC 網站上通知強化 for LINE 頁面所描述的內容，請在同層儲存庫 `../HoleyCC` 中更新這些頁面。這些頁面包括 `Pages/Tools/NotificationEnhancerForLINE/` 中的頁面（介紹、自訂、更新紀錄、隱私權及聯絡）、`Pages/Projects.cshtml` 中的專案卡片，以及 `wwwroot/images/applications/line-notification-enhancer/` 與 `files/applications/line-notification-enhancer/` 中的資源。英文與繁體中文頁面應與應用程式目前的功能、設定、標籤及隱私權行為保持一致，尚未發行的功能應標示其加入的版本。發行後，請在使用者確認發布後執行 `bash tools/sync-history.sh`，將應用程式記錄檔組複製為 `files/applications/line-notification-enhancer/update-history.en-us.md` 與 `update-history.zh-tw.md`，並將兩個檔案上傳至 holey.cc；加上 `-n` 則只檢查與比較。請遵循 HoleyCC 儲存庫本身的指示，在其更新記錄中記錄網站變更，並在該儲存庫執行 `dotnet build`。若變更不影響網站，請在回報中說明。
- 若要部署 HoleyCC 網站，請先執行 `~/Programmings/docker-operate.sh --build --push --image holey-cc`，此指令稿會以 `../HoleyCC` 中的檔案建置 `holey-cc` 映像檔，並推送至私有登錄庫。將 HoleyCC 儲存庫推送至 GitHub 並不會部署網站。僅在使用者要求時部署，並請先提交網站變更，因為映像檔會包含尚未提交的檔案。接著透過 SSH 在伺服器上執行 `sudo ~/scripts/docker/docker-operate.sh --pull --restart --service holey-cc`，以提取新的映像檔並重新建立容器；請使用使用者本人的帳號，而非 `.env` 中的上傳帳號。只使用 `--restart` 而未加上 `--pull` 時，會繼續使用舊的映像檔。推送步驟會要求輸入登錄庫密碼，伺服器步驟會要求輸入 `sudo` 密碼，因此若沒有互動式終端機，請將指令提供給使用者執行。在伺服器上執行指令前，請先讓使用者看過該指令。即使有步驟失敗，伺服器的指令稿仍會以 `Done.` 結束，因此請確認其輸出同時包含 `Pulled: holey-cc` 與 `Recreated: holey-cc`，再確認 holey.cc 的線上頁面已顯示變更，若未顯示請告知使用者。更新紀錄由 `tools/sync-history.sh` 另行發布，不需要部署。
- 完成前，請確認每項變更都已記錄在適當的雙語記錄檔組。回報變更內容、通過的檢查，以及無法執行的檢查。

## Git 提交

- 不得對 Git 提交訊息強制換行，包括僅建議使用者提交的訊息。無論長度為何，主旨應保持在單一行，內文每個段落也應保持在單一行，段落之間以空白行分隔。

## 發布至 GitHub

- GitHub 儲存庫為 `https://github.com/ychsieh95/LINE-Notification-Enhancer`，設定為 `github` 遠端。該處絕不可出現本機開發歷史或其提交訊息。只有與開發分支沒有共同歷史的本機 `public` 分支會發布至該處，並對應至 `main`。
- 絕不可將 `main`、`release-*` 分支、其他開發分支，或指向開發提交的標籤推送至 `github`。絕不可對其使用 `git push --all`、`git push --mirror` 或 `git push --tags`，也不可在開發分支上使用 VS Code 的「Publish Branch」命令。絕不可在 `public` 與開發分支之間合併或重定基底。
- 僅在使用者要求時推送。請先在開發分支提交變更，再從該分支將目前的檔案以一個新提交加入 `public`，無須切換分支：`git branch -f public "$(git commit-tree 'HEAD^{tree}' -p public -m "MESSAGE")"`。`MESSAGE` 會公開，因此只描述發布的成果。
- 更新時務必保留 `-p public`，讓新提交接續已發布的歷史。若缺少此參數，`public` 會成為不相關的新歷史，GitHub 會拒絕推送。若發生此情況，請勿強制推送：請執行 `git fetch github`，以 `git branch -f public github/main` 重設分支，再以 `-p public` 重新建立提交。
- 發行版本時，請使用 `Release VERSION_NAME (VERSION_CODE): SUMMARY` 作為 `MESSAGE`，例如 `Release 1.2.8 (29): SUMMARY`。只有已提交的檔案會發布，因此請先檢查 `git status`。所有納入版本控制的內容都會公開，包括 `docs/update-history/project/`、`AGENTS.md` 與 `CLAUDE.md`，且即使日後移除，仍會留在公開歷史中。推送前，請檢查新增與變更的檔案（包括記錄檔與螢幕截圖）是否含有機密、個人資訊或真實訊息。
- 推送前，請執行 `git log --oneline public` 確認只列出公開提交，並執行 `git diff HEAD public` 確認檔案一致。接著執行 `git push github`；除非使用者明確要求，否則絕不可強制推送。
- 推送尚無 GitHub 發行版本的 `versionName` 時，`.github/workflows/release.yml` 會以標籤 `vVERSION` 發布已簽署的 APK，該標籤由 GitHub 建立於公開提交上。推送發行版本前，請以 `python3 tools/release-notes.py VERSION` 預覽其說明，並告知使用者此次推送會發布發行版本。完成後，請確認工作流程已通過且已附上 APK。
- GitHub APK 以 `.signing/github-release.jks` 簽署，絕不使用 Play 上傳金鑰。絕不可更換該金鑰，否則已安裝的版本將無法更新。工作流程從儲存庫密鑰 `RELEASE_KEYSTORE_BASE64` 與 `RELEASE_KEYSTORE_PASSWORD` 讀取該金鑰。
- 在開發儲存庫的新複本中，請以 `git remote add github https://github.com/ychsieh95/LINE-Notification-Enhancer.git` 與 `git config remote.github.push refs/heads/public:refs/heads/main` 設定遠端，讓 `git push github` 只發布 `public`。若該處沒有 `public`，請以 `git fetch github` 與 `git branch --no-track public github/main` 還原。

## 發行建置

- 這些規則適用於所有 Google Play 軌道：封閉測試（目前為 `alpha` 測試群組）、公開測試與正式版。
- 準備發行版本前，請使用使用者提供的 Play 軌道、發行版本名稱與版本代碼。若任一值缺少或不明確，請在變更發行中繼資料或建置成品前，要求使用者提供或確認。
- 將發行成品封存於 `releases/version-VERSION_CODE (VERSION_NAME)/`，其中 `VERSION_CODE` 是已確認的 Android 數字版本代碼，`VERSION_NAME` 是已確認的版本名稱，例如 `releases/version-17 (alpha 1.16)/`。`releases/` 目錄由 Git 忽略，且與可隨時刪除的 `build/` 輸出分開，因此清除建置輸出時，絕不可移動或刪除發行封存。由於版本代碼在所有 Play 軌道間皆不重複，所有軌道共用此目錄配置；請在 `releases/README.en-US.md` 與 `releases/README.zh-TW.md` 的對應軌道章節中記錄所屬軌道。
- 保留每個發行版本的建置成品。不得刪除、重新命名、移動或覆寫較早的 `releases/version-*` 目錄或其中的檔案，重新建置、重新簽署或清理時亦同；只能變更此次發行的新目錄。每個版本都要同時保留其發行建置封存與螢幕截圖組。
- 用於上傳的 Android App Bundle（`.aab`）必須以現有的 Play 上傳金鑰簽署，該金鑰及其憑證資訊存放在已忽略的 `.signing/` 目錄。絕不可將簽署金鑰或憑證資訊存放在 `build/` 或 `releases/` 底下。絕不可將未簽署的套件當作可上傳版本。請驗證最終封存套件的簽章，並確認其簽署憑證指紋與先前獲接受的 Play 上傳套件相符。
- 每次完成發行建置後，請詢問使用者是否要為此發行版本重新產生螢幕截圖。除非使用者確認，否則不得重新整理或修改任何螢幕截圖。若使用者拒絕，請保持所有螢幕截圖檔案不變，並在發行報告中註明未重新產生螢幕截圖。
- 若使用者確認，請先將最新的 `docs/store-listing/screenshots/version-*` 目錄複製為此發行的新目錄 `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/`，讓每個發行版本各自保留一組以擷取來源發行版本命名的螢幕截圖，並更新 `README.md` 與 `README.zh-TW.md` 中的螢幕截圖連結。接著在虛擬裝置上以虛構訊息，從同一個原始碼版本重新擷取所有英文（美國）與繁體中文（台灣）螢幕截圖。執行 `bash docs/store-listing/screenshots/capture.sh --serial EMULATOR_SERIAL --no-start --locale all --output "docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/app"` 以更新 `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/app/en-US/` 與 `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/app/zh-TW/`，檢查擷取的圖片，並在回報發行完成前將此次更新記錄在雙語專案記錄中。
- 保留每個發行版本的螢幕截圖組。不得刪除、重新命名、移動或覆寫較早的 `docs/store-listing/screenshots/version-*` 目錄或其中的檔案，重新產生螢幕截圖或清理時亦同；只能變更此次發行的新目錄。
- 重新產生螢幕截圖時，也請更新 `docs/store-listing/screenshots/version-VERSION_CODE (VERSION_NAME)/store/` 下已完成的英文（美國）與繁體中文（台灣）Play 商店螢幕截圖。將每種完整的視覺處理方式保存在以風格命名的子目錄中，各自包含 `en-US/`、`zh-TW/` 與 `source/` 目錄；不得以一種風格覆寫另一種風格。在全部七張面板與兩種語系中一致地保留各風格，使用精簡且以功能為主的文案及加框的最新應用程式畫面，讓各語系的面板構圖、視覺進程與翻譯含意保持一致，並在回報發行完成前檢查每張完成的圖片。
- 完成發行後，請提供遵循先前發行提交風格的 Git 提交訊息。若發行變更包含 `AGENTS.md`，請提供兩則提交訊息：一則涵蓋 `AGENTS.md` 及其對應專案記錄項目以外的所有發行變更，另一則涵蓋 `AGENTS.md` 及該記錄項目。
- 回報已完成的發行版本時，請使用以下確切的版本資訊格式：

```php-template
<zh-TW>
在此輸入或貼上 zh-TW 的版本資訊
</zh-TW>
<en-US>
在此輸入或貼上 en-US 的版本資訊
</en-US>
```
