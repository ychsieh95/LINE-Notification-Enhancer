# 使用 Android 裝置串流擷取各廠牌設定畫面

[English (US)](README.md)

本指南說明如何不使用 Android Studio 或 Android 專案，只用命令列設定 Android 裝置串流（Android Device Streaming）與 Android 合作夥伴裝置實驗室（Android Partner Device Labs），並透過 Google 與合作廠商的真實遠端手機，逐步擷取通知強化 for LINE 要求使用者變更之系統設定的真實畫面。指令碼位於 [`tools/device-streaming/`](../../tools/device-streaming/)，擷取畫面位於 [`screenshots/`](screenshots/)。

所有擷取畫面都是透過 `adb exec-out screencap` 從未經修改的真實遠端裝置取得。請勿編輯、合成或重製這些畫面，也不要以模擬器畫面取代廠商畫面。應用程式畫面中的聊天內容都是偵錯組建的虛構示範資料。

## 官方參考資料

- [Android Device Streaming](https://developer.android.com/studio/run/android-device-streaming)
- [Android CLI：`android device remote`](https://developer.android.com/tools/agents/android-cli/commands/device_remote)
- [Android CLI 下載](https://developer.android.com/tools/agents/android-cli/download)
- [Firebase 用量配額與定價：Android Device Streaming](https://firebase.google.com/docs/test-lab/usage-quotas-pricing)

## 費用與配額

每個 Firebase 專案每月有 30 分鐘免費的裝置串流時間。Spark（免費）方案在用完配額後無法再預約。Blaze 方案同樣有 30 分鐘免費時間，超出部分每分鐘 0.15 美元；預算快訊不會限制用量。除非 Google 另有說明，合作夥伴裝置實驗室的裝置採用一般裝置串流定價。2026 年 12 月擷取時，`line-notification-enhancer` 專案已啟用帳單，五次工作階段共使用約 82 分鐘。

預約時間從預約開始計算到移除為止，不論是否正在使用裝置。新預約為 15 分鐘，可用 `android device remote extend ID --duration=分鐘數` 延長。提早移除預約會退還未使用的分鐘數。請在預約前準備好 APK 與要擷取的路徑，完成後立即釋放裝置。

## 需求

| 項目 | 本專案使用的位置 | 說明 |
| --- | --- | --- |
| Android SDK | `~/Android/Sdk` | 直接沿用。可用 `ANDROID_SDK_ROOT` 或 `ANDROID_HOME` 覆寫。 |
| ADB | `~/Android/Sdk/platform-tools/adb` | 不需要在 `PATH` 中；指令碼會以完整路徑呼叫。 |
| Android CLI | `~/.android/bin/android-cli` | 使用的版本為 1.1.17123800。`PATH` 中的 `android` 指令或 `ANDROID_CLI` 優先。 |
| 金鑰圈工具 | `libsecret-tools` | 讓 CLI 將 Google 更新權杖存放在系統金鑰圈，而不是純文字檔。 |
| Python 3 | 系統的 `python3` | 執行介面操作工具並讀取 UI Automator 傾印。 |

## 一次性設定

1. 安裝或更新 Android CLI。若尚未安裝，只為目前使用者安裝：

   ```bash
   curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash
   ```

   若已安裝，以 `~/.android/bin/android-cli update` 更新。

2. 安裝金鑰圈工具後登入。登入時會在瀏覽器開啟 Google 的 OAuth 頁面，並等待最多 5 分鐘；若瀏覽器沒有開啟，請自行開啟顯示的網址：

   ```bash
   sudo apt install libsecret-tools
   ~/.android/bin/android-cli auth login
   ~/.android/bin/android-cli auth status
   ```

3. 選擇 Firebase 專案。你需要該專案的編輯者或擁有者權限，或 Firebase Test Lab Direct Access Admin 與 Service Usage Consumer 角色。可以在 [Firebase 控制台](https://console.firebase.google.com/)免費建立新的 Spark 專案。本儲存庫使用 `line-notification-enhancer`；若要使用其他專案，請設定 `DS_PROJECT` 或傳入 `--project`。

4. 在該專案的 Google Cloud 控制台啟用 [Device Streaming API](https://console.cloud.google.com/apis/library/devicestreaming.googleapis.com)（`devicestreaming.googleapis.com`），並在[合作夥伴裝置實驗室](https://console.cloud.google.com/omnilab/partner-lab)頁面開啟需要的廠商。目前專案已開啟小米、HONOR 與傳音實驗室；OPPO 與 OnePlus 手機出現在一般目錄中。目錄中沒有 vivo 或 iQOO 手機，因此未涵蓋 vivo。

5. 檢查準備狀態與目錄：

   ```bash
   bash tools/device-streaming/discover.sh            # Google、Samsung、小米、OPPO、OnePlus、vivo
   bash tools/device-streaming/discover.sh --all      # 所有廠商
   ```

## 指令碼

所有指令碼都可用 `-h` 顯示說明。指令碼會讀取 `DS_PROJECT`、`DS_APP_ID`（預設為 `cc.holey.linenotificationenhancer.debug`）與 `DS_OUTPUT`（預設為 `docs/manufacturer-settings/screenshots`）。

| 指令碼 | 用途 |
| --- | --- |
| `discover.sh [--all] [REGEX]` | 顯示專案準備狀態、以 `CODENAME/API` 表示的相符機型，以及進行中的預約。 |
| `connect.sh CODENAME/API` | 預約裝置、連接到本機 adb 伺服器、等待開機完成，並輸出 `RESERVATION=` 與 `SERIAL=`。連線失敗時會釋放預約。 |
| `ui.sh -s SERIAL --locale LOCALE COMMAND...` | 操作裝置以逐步擷取畫面。可在一次呼叫中串接 `texts`、`tap REGEX`、`tapn REGEX N`、`tapxy X Y`、`scrollto REGEX`、`swipeup`、`swipedown`、`back`、`home`、`start ARGS... ;`、`wait S` 與 `shot FLOW/NN-NAME`。 |
| `release.sh RESERVATION...` 或 `release.sh --all` | 中斷連線並移除預約，然後列出仍在進行中的預約。 |
| `open-screen.sh -s SERIAL SCREEN` | 以 Intent 或元件直接開啟一個具名設定畫面。裝置沒有該畫面時以代碼 2 結束。 |
| `capture.sh -s SERIAL SCREEN` | 將單一畫面儲存為裝置目錄中的 `SCREEN.png` 與 `SCREEN.xml`。 |
| `session.sh CODENAME/API` | 無人值守的快速調查：預約、驗證 adb 與 UI Automator、安裝 APK、以 `open-screen.sh` 各開啟並擷取一次畫面、列出廠商設定活動，然後釋放。不會擷取中間步驟。 |

## 逐步擷取一部裝置

先組建示範 APK，避免在預約時間內組建：

```bash
bash tools/build-debug.sh --mode demo
```

接著對每部裝置：

1. 預約並連線，保留兩個值：`eval "$(bash tools/device-streaming/connect.sh a16x/36)"`。
2. 以 `adb -s "$SERIAL" shell settings get system system_locales` 檢查系統語言。若不是英文（美國），請在手機的「設定」中變更（`ui.sh ... start -a android.settings.LOCALE_SETTINGS \;` 會開啟語言頁面）。shell 使用者無法直接設定系統語言；`cmd locale` 只能設定個別應用程式的語言。
3. 不使用 `-g` 安裝應用程式，讓 Android 顯示真實的通知權限提示：`adb -s "$SERIAL" install build/outputs/line-notification-enhancer-debug.apk`。
4. 從應用程式開始，依照使用者實際的操作路徑儲存每個畫面。用 `texts` 查看畫面內容，再串接下一步的點選與擷取：

   ```bash
   U="bash tools/device-streaming/ui.sh -s $SERIAL --locale en-US"
   $U start -n cc.holey.linenotificationenhancer.debug/cc.holey.linenotificationenhancer.LauncherActivity \; \
      shot 00-app/01-conversations tap 'Finish setup.*' shot 00-app/02-permissions \
      tap 'Open settings' wait 1 shot 01-notification-access/01-app-dialog texts
   ```

5. 在「設定」中將系統語言改為 繁體中文（台灣），解除安裝後重新安裝應用程式，讓每項權限都從頭開始，再以 `--locale zh-TW` 和中文標籤重複相同流程。請勿重播英文的點選座標：換行的標籤會讓列與按鈕位置改變。
6. 釋放裝置：`bash tools/device-streaming/release.sh "$RESERVATION"`。任何中斷的執行之後，請以 `bash tools/device-streaming/release.sh --all` 確認。

指令碼會以預約新增的序號選取遠端裝置，因此不會影響連接到 adb 的其他手機或模擬器。使用 1.2.2 之前的應用程式版本時，若點選底部面板的按鈕沒有反應，請用 `tapxy` 點選按鈕的上半部；請參閱[對應用程式的發現](#對應用程式的發現)。

## 輸出結構

```text
docs/manufacturer-settings/screenshots/
  廠商/機型/android-版本-api-SDK/
    en-US/ 與 zh-TW/
      流程/NN-步驟.png      未經編輯的裝置擷取畫面，依使用者看到的順序排列
      流程/NN-步驟.xml      同一畫面的 UI Automator 階層
      index.tsv             檔案、前景活動、組建指紋、擷取時間（UTC）
      actions.log           點選、滑動與擷取的記錄（含座標），作為路徑記錄
```

同一部裝置的兩種語言一律有相同的檔案清單。每部裝置的流程資料夾都採用相同編號，裝置沒有該設定時則省略該流程：

| 流程 | 內容 |
| --- | --- |
| `00-app` | 設定前的聊天室、權限授權頁面，以及設定完成後的聊天室 |
| `01-notification-access` | 權限授權 → 通知存取權 → 應用程式對話框 → 系統清單 → 應用程式 → 確認 → 回到應用程式 |
| `02-notifications` | Android 通知權限提示與結果 |
| `03-battery-optimization` | 權限授權 → 省電白名單 → 應用程式對話框 → 系統要求（或廠商的替代頁面）→ 結果 |
| `04-…` 廠商流程 | Samsung 的永不自動進入休眠的應用程式、小米的後台啟動管理與省電策略，或 OPPO 與 OnePlus 的背景行為 |
| `04-suggested` 至 `07-…` | 建議項目：保持應用程式啟用（應用程式資訊）、背景使用（應用程式資訊 → 電池），以及 Pixel 上的手機廠商省電設定（省電模式） |
| `08-app-ui` | 示範情境中的聊天室、控制中心與通知設定 |
| `website-light` | HoleyCC「設定指南」中此裝置的步驟，採用應用程式的淺色外觀與綠色強調色，檔名與指南的截圖檔名相同（例如 `03-access-list.png`）。指南使用寬度 720 像素的 WebP 副本。 |

Pixel 9、Galaxy S25（`sm-s931n`，系統語言為韓文）與 Xiaomi 14（`23127pn0cg`）的裝置根目錄中，也保留了先前以 `session.sh` 擷取的單一畫面。

## 裝置

| 廠商 | 機型 | 目錄 ID | Android | 廠商系統與組建 | 資料夾 | 工作階段 |
| --- | --- | --- | --- | --- | --- | --- |
| Google | Pixel 9 | `tokay/36` | 16（API 36） | 原生 Android，CP1A.260505.005 | [`google/pixel-9/android-16-api-36`](screenshots/google/pixel-9/android-16-api-36/) | 19 分鐘 |
| Samsung | Galaxy A16 5G（SM-S166V） | `a16x/36` | 16（API 36） | One UI 8.0，S166VUDS3CYJ1 | [`samsung/sm-s166v/android-16-api-36`](screenshots/samsung/sm-s166v/android-16-api-36/) | 20 分鐘 |
| 小米／Redmi | Redmi Note 13 Pro 5G（2312DRA50G） | `xiaomi_lab_garnet/34` | 14（API 34） | HyperOS 1.0.12.2.UNRMIXM | [`xiaomi/2312dra50g/android-14-api-34`](screenshots/xiaomi/2312dra50g/android-14-api-34/) | 19 分鐘 |
| OPPO | A79 5G（CPH2557） | `OP573DL1/34` | 14（API 34） | ColorOS 14.0，CPH2557_14.0.0.1101(EX01) | [`oppo/cph2557/android-14-api-34`](screenshots/oppo/cph2557/android-14-api-34/) | 15 分鐘 |
| OnePlus | Nord CE 2 Lite 5G（CPH2381） | `OP535DL1/34` | 14（API 34） | OxygenOS 14.0，CPH2381_14.0.0.2000(EX01) | [`oneplus/cph2381/android-14-api-34`](screenshots/oneplus/cph2381/android-14-api-34/) | 9 分鐘 |
| vivo | 無法使用 | 無 | 無 | Funtouch OS | 無 | 無 |

## 已驗證的操作路徑

以下路徑於 2026 年 12 月在上述裝置上實際操作。英文標籤取自英文（美國），繁體中文標籤取自 繁體中文（台灣）。

### 所有裝置

- 通知存取權：權限授權 → 通知存取權 → 開啟設定 → 應用程式對話框中的「開啟設定」→ 系統清單 → 通知強化 for LINE → 開啟存取權 → 確認。Pixel 與小米會開啟含「授予通知存取權」（Allow notification access）的詳細頁面；Samsung 在清單中點選應用程式後會直接顯示確認；OPPO 與 OnePlus 會開啟含「授予通知存取權」的詳細頁面。
- 通知權限：權限授權 → 通知 → 開啟設定 會顯示 Android 的提示「要允許「通知強化 for LINE」傳送通知嗎？」。
- 省電白名單：權限授權 → 省電白名單 → 開啟設定 → 應用程式對話框中的「允許」→ Android 的要求 → 允許。Pixel、OPPO 與 OnePlus 顯示「允許應用程式隨時在背景執行？」；Samsung 顯示「停止最佳化電池用量嗎？」；小米會以自己的省電策略頁面取代此要求（見下方）。

### Google Pixel 9，Android 16

- 背景使用：應用程式資訊 → 應用程式電池用量 → 允許在背景使用 → 無限制（App info → App battery usage → Allow background usage → Unrestricted）。
- 保持應用程式啟用：應用程式資訊 → 未使用的應用程式設定 → 管理未使用的應用程式（Unused app settings → Manage app if unused）。應用程式擁有通知存取權時，此開關為關閉且呈灰色。
- 手機廠商省電設定會開啟「省電模式」（Battery Saver）。

### Samsung Galaxy A16 5G，One UI 8.0

- 永不自動進入休眠的應用程式：權限授權 → 前往設定 會開啟 電池 → 背景用量上限 → 永不自動進入休眠的應用程式 → 新增應用程式（+）→ 選取通知強化 for LINE → 新增（Battery → Background usage limits → Never auto sleeping apps → Add）。
- 背景使用：應用程式資訊 → 電池 → 不受限制（App info → Battery → Unrestricted）。
- 保持應用程式啟用：應用程式資訊 → 管理未使用的應用程式，應用程式擁有通知存取權時為關閉且呈灰色。

### 小米 Redmi Note 13 Pro 5G，HyperOS 1.0

- 通知存取權會多出 HyperOS 的「危險」（Danger）警告：勾選「我已知曉可能存在的風險…」，等待「確定」倒數結束後點選「確定」。之後沒有 Android 的確認對話框。
- 省電白名單會開啟省電策略的「後臺配置」（Background settings）；選擇「無限制」（No restrictions）。
- 自動啟動：設定 → 應用程式設定 → 授權管理 → 後台啟動管理 → 開啟通知強化 for LINE（Settings → Apps → Permissions → Background autostart）。此版本的應用程式資訊與「其他權限管理」中沒有自動啟動開關。
- 省電策略：應用程式資訊 → 省電策略（Battery saver）顯示「無限制」。

### OPPO A79 5G（ColorOS 14.0）與 OnePlus Nord CE 2 Lite 5G（OxygenOS 14.0）

- 背景行為：應用程式資訊 → 耗電管理 → 允許完全背景行為 → 允許（App info → Battery usage → Allow background activity → Allow）。「允許喚醒前景」（Allow foreground activity）已開啟。取得省電白名單後背景行為仍為關閉，因此需要這個步驟。
- 自動啟動：不存在。兩部手機的應用程式資訊、設定 → 應用程式、特殊應用程式存取權中都沒有自動啟動開關，也沒有啟動管理員活動。

## 對應用程式的發現

以下為在裝置上觀察到的狀況，僅在此記錄，未修改應用程式：

- 在使用三按鈕導覽的手機上（Samsung、小米、OPPO、OnePlus），應用程式底部面板最下方的按鈕曾位於導覽列下方，點選按鈕下半部時會點到導覽列，例如在 Samsung 上會點到「主畫面」。擷取畫面中可看到這個重疊。此問題已於 1.2.2 修正：底部面板現在會為導覽列保留空間。已在 Galaxy A16、Redmi Note 13 Pro、OPPO A79 與 OnePlus Nord CE 2 Lite 上確認修正，點選「開啟設定」的下緣即可開啟設定；`website-light` 擷取畫面可看到修正後的結果。權限授權頁面本身不受影響，捲動到底時最下方的按鈕會位於導覽列上方。
- One UI 8.0 將清單命名為「永不自動進入休眠的應用程式」（Never auto sleeping apps），「背景使用限制」的繁體中文為「背景用量上限」。應用程式則寫作「永不休眠的應用程式」（Never sleeping apps）與「背景使用限制」。
- 在 One UI 8.0 上，已取得省電白名單的應用程式不會出現在「永不自動進入休眠的應用程式」的選取清單中。Samsung 選取清單的擷取畫面是在以 `cmd deviceidle whitelist -套件名稱` 移除白名單後擷取，之後再以 應用程式資訊 → 電池 → 不受限制 恢復；因此 Samsung 的背景使用流程從「最佳化」開始。
- 在 HyperOS 1.0 上，自動啟動不在應用程式資訊中（應用程式的小米步驟指示在此尋找），而是在 設定 → 應用程式設定 → 授權管理 → 後台啟動管理。
- 在 HyperOS 1.0 上，從省電策略頁面返回後，權限授權頁面仍將省電白名單顯示為「需要設定」，直到重新開啟應用程式。
- ColorOS 14.0 與 OxygenOS 14.0 沒有「允許自動啟動」開關，繁體中文標籤為「耗電管理」與「允許完全背景行為」；應用程式則寫作「允許自動啟動」、「耗電量」與「允許背景活動」。
- Android 16 將應用程式資訊中的設定命名為「管理未使用的應用程式」（Manage app if unused）；應用程式寫作「未使用時暫停應用程式活動」或「未使用時移除權限」。小米仍使用「暫停閒置應用程式的活動」。
- 偵錯組建的套件名稱 `cc.holey.linenotificationenhancer.debug` 會出現在 Pixel 應用程式資訊的最下方。

## 限制

- 遠端實驗室裝置是共用的測試手機。應用程式清單中包含 `androidx.test.orchestrator` 等 Google 測試基礎設施，且每次預約後都會清除資料。
- adb 連線以 `shell` 使用者執行。無法使用 root、`adb root`，也無法變更受保護的系統設定。
- OPPO A79 5G 的地區清單中沒有台灣，因此其繁體中文擷取畫面使用 繁體中文 搭配美國地區（`zh-Hant-US`）。畫面文字相同；日期與時間格式依照美國地區。
- 被系統或廠商標示為安全的畫面可能傳回黑色影像或無法取得 PNG；`ui.sh` 與 `capture.sh` 不會儲存非 PNG 的結果。
- 在繁體中文的 OxygenOS 14 上，剛允許通知權限後，「應用程式資訊」的「通知管理」可能仍顯示「不允許」，開啟一次「通知管理」後才會更新；權限本身已允許。在 Android 16 上，系統語言剛變更後，「應用程式電池用量」頁面可能仍以英文顯示應用程式名稱。擷取畫面呈現的是手機摘要更新後實際顯示的內容。
- 以 `--sdk` 執行 Android CLI 時無法啟動背景連線，因此指令碼改以 `ANDROID_HOME` 傳入 SDK 路徑。
