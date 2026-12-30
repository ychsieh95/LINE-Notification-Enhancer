# 模擬器截圖流程

[English (US)](README.md) | [繁體中文（台灣）](README.zh-TW.md)

此流程從既有的應用程式畫面擷取模擬器的實際像素。它會安裝隔離的 Debug 應用程式 `cc.holey.linenotificationenhancer.debug`。Debug 專用的入口活動會在處理程序記憶體中選用固定的虛構資料，不會寫入一般訊息緩衝區或偏好設定；示範模式啟用時，通知監聽器也會忽略傳入的 LINE 通知。Release 來源集不包含此入口活動或控制器。

固定的測試資料時鐘為 `2026-06-15 09:41:00 Asia/Taipei`（`DemoFixtures.REFERENCE_TIME`）。預設擷取包含各自獨立的 English (US) 與繁體中文（台灣）介面及測試資料。若要變更虛構聯絡人或訊息，請編輯 `app/src/main/java/cc/holey/linenotificationenhancer/DemoFixtures.java`，再執行 `bash tools/test.sh`。

若因本機缺少必要工具，導致無法執行模擬器截圖、裝置儀器測試、Gradle Release 建置或 ShellCheck，本文件也說明如何設定環境。

## 需求

- 具備 Bash 與 Python 3 的 Kubuntu。
- 包含 Platform Tools、Emulator、Android 36.1 及 Build Tools 36.1.0 的 Android Studio SDK。
- 完整的 JDK 17 以上版本。專案輔助腳本會自動找出 Android Studio 的 JDK。
- 已存在的手機規格 AVD，建議為直向 1080 × 1920 以上解析度。
- 需要硬體加速時，須具備 KVM 存取權限。

所有指令都應從專案根目錄，在一般 Ubuntu/KDE 主機終端機中執行。即使 Android SDK 已正確安裝，受限制的容器或程式開發代理沙箱仍可能禁止 ADB 開啟伺服器通訊端。

### 已確認的工作站環境

本文件已依照下列工作站環境調整：

| 元件 | 版本 |
| --- | --- |
| Android Studio | Quail 1, 2026.1.1 Patch 2 (`AI-261.23567.138.2611.15646644`) |
| Android Studio 執行環境 | JetBrains Runtime 21.0.10 |
| 作業系統 | Ubuntu 26.04.1 LTS、KDE Plasma 6.6.6、Wayland |
| 專案 Android Gradle Plugin | 9.2.1 |
| 必要 Gradle | 9.4.1 |
| 專案 SDK | Android 36.1，compile SDK 36、minor version 1 |

Quail 1 支援 AGP 7.1 至 9.2，因此本專案使用的 AGP 9.2.1 相容。AGP 9.2 需要 Gradle 9.4.1 及至少 JDK 17。此工作站隨附的 JBR 21 可使用，且專案腳本接受任何完整的 JDK 17 以上版本。

## 1. 設定 Android SDK 並建立 AVD

截圖工具需要一個已存在的 Android 虛擬裝置（AVD）。工具不會自行下載系統映像檔、建立 AVD 或清除模擬器資料。

在 Android Studio Quail 1 中：

1. 按 **Ctrl+Shift+A** 開啟 **Find Action**，搜尋 `Device Manager`，再執行符合的動作。
2. 選擇或建立裝置。
3. 使用裝置名稱 `Pixel 7 (API 36.0)`。
4. 啟動裝置，並等待 Android 完成開機。
5. 確認命令列 AVD 名稱。截圖指令使用 `Pixel_7_API_36.0`。

若 SDK 不在 `$HOME/Android/Sdk`，請設定 `ANDROID_SDK_ROOT` 或 `ANDROID_HOME`，再確認 AVD：

```bash
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"

"$ANDROID_SDK_ROOT/emulator/emulator" -list-avds
```

若硬體加速無法使用，請安裝 KVM 支援，並將帳號加入 `kvm` 群組：

```bash
sudo apt install qemu-kvm
sudo usermod -aG kvm "$USER"
```

變更群組後請登出再登入，接著確認權限：

```bash
test -r /dev/kvm && test -w /dev/kvm && echo "KVM ready"
```

由於此桌面使用 KDE Wayland，請先以預設方式啟動模擬器。若視窗空白、閃爍或在開機前失敗，請只關閉該 AVD，並透過 XWayland 重試：

```bash
QT_QPA_PLATFORM=xcb docs/store-listing/screenshots/capture.sh \
  --avd "Pixel_7_API_36.0" \
  --output docs/store-listing/screenshots \
  --locale all
```

也可在 Device Manager 編輯 AVD，將 **Emulated Performance → Graphics** 從硬體／自動改成軟體。只有預設繪圖器失敗時才使用此備援設定。

## 2. 擷取截圖

讓工具自動啟動及管理指定的 AVD：

```bash
docs/store-listing/screenshots/capture.sh \
  --avd "Pixel_7_API_36.0" \
  --output docs/store-listing/screenshots \
  --locale all
```

若要使用已啟動的模擬器，請先列出裝置，再傳入正確的序號：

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

請勿在未檢查 `adb devices -l` 的情況下直接複製範例序號。若已從 Android Studio 啟動 `Pixel_7_API_36.0`，`--avd` 指令會重複使用該模擬器，不會啟動第二份。若同時執行多份相同 AVD，請使用 `--serial` 明確選擇其中一個。

使用 `--scenarios` 並以逗號分隔部分情境 ID，即可只擷取部分畫面。由腳本啟動的模擬器會在結束時關閉，傳入 `--keep-emulator` 可讓它繼續執行。`--timeout` 設定開機與就緒的等待時間，預設為 180 秒。執行 `docs/store-listing/screenshots/capture.sh --help` 查看所有選項。

工具會拒絕實體裝置，所有裝置操作一律以 `adb -s` 指定目標，會還原螢幕方向設定，驗證 PNG 簽章與直向尺寸，且只會關閉由它自己啟動的模擬器處理程序。

| 情境 | 實際應用程式頁面 | 輸出 |
| --- | --- | --- |
| `home` | 控制中心：狀態、設定進度與設定類別 | `01-home.png` |
| `conversations` | 聊天室清單 | `02-conversations.png` |
| `conversation-detail` | 聊天室預覽／詳細資料 | `03-conversation-detail.png` |
| `settings` | 通知設定 | `04-settings.png` |
| `themes` | 外觀：主題、強調色、應用程式圖示與語言 | `05-themes.png` |
| `notification-layout` | 原生與對齊的通知版面 | `06-notification-layout.png` |
| `app-icons` | 應用程式圖示顏色與預覽 | `07-app-icons.png` |
| `theme-technology` | 「科技」主題的聊天室列表（深色） | `08-theme-technology.png` |
| `theme-lovebirds` | 「愛情鳥」主題的外觀頁面 | `09-theme-lovebirds.png` |

`--locale all` 會分別擷取 English (US) 與繁體中文（台灣）版本，並將上表每個檔案寫入指定輸出目錄下的 `en-US/` 與 `zh-TW/`。若只要一種語言，請使用 `--locale en-US` 或 `--locale zh-TW`，檔案會寫入對應的語系子目錄。

手動檢查時，僅限偵錯版本的 `ScreenshotDemoActivity` 也接受 `--es theme dark` 與 `--es color blue`、`yellow` 或 `gray`，以深色主題或其他強調色顯示虛構資料。`capture.sh` 使用「經典」主題的淺色外觀與預設的綠色強調色；`theme-technology` 與 `theme-lovebirds` 則例外，用於 Play 商店主題畫面中的兩支手機。`--es scenario support-thanks` 會開啟「贊助開發」，並像剛完成贊助一樣播放愛情鳥感謝動畫，不會實際購買；此情境僅供手動檢查，不會擷取截圖。`--es scenario support-tiers` 會開啟「贊助開發」，並在建置指令稿的版本中以虛構價格顯示四種贊助金額；同樣僅供手動檢查。

本專案沒有 `notifications` 截圖情境。應用程式實作的是強化後的 Android 系統通知，並沒有應用程式內通知頁面；憑空製作此頁面會誤導產品功能。

本專案刻意不提供 Gradle Wrapper，因此腳本使用專案內不需額外相依套件的 `tools/build-debug.sh`。Android Studio／Gradle 仍可辨識標準專案結構，其 Debug 建置也使用相同的 `src/debug` 入口與 `.debug` 應用程式 ID 後綴。

## 3. 啟動 ADB 並執行裝置儀器測試

ADB 必須在不受限制的主機終端機中執行。請啟動模擬器，再初始化 ADB 伺服器：

```bash
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
ADB="$ANDROID_SDK_ROOT/platform-tools/adb"

"$ADB" start-server
"$ADB" devices -l
```

將 `SERIAL` 設定為 ADB 實際列出的模擬器序號：

```bash
SERIAL="emulator-5554"

"$ADB" -s "$SERIAL" shell getprop ro.kernel.qemu
"$ADB" -s "$SERIAL" shell getprop sys.boot_completed
```

兩個屬性都必須回傳 `1`。接著建置並安裝 Debug 應用程式與測試 APK：

```bash
bash tools/build-debug.sh
bash tools/build-notification-test.sh

"$ADB" -s "$SERIAL" install -r \
  build/outputs/line-notification-enhancer-debug.apk

"$ADB" -s "$SERIAL" install -r \
  build/outputs/notification-test.apk
```

在 Android 13 以上版本，請授予隔離 Debug 應用程式正常的通知執行階段權限：

```bash
"$ADB" -s "$SERIAL" shell pm grant \
  cc.holey.linenotificationenhancer.debug \
  android.permission.POST_NOTIFICATIONS
```

執行全部儀器測試套件：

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

每個測試套件都必須以 `OK` 結束，並顯示 `PASS` 結果。這些指令不會授予通知存取權，也不會規避 Android 安全控制。

### ADB 疑難排解

若 ADB 在一般終端機中無法開啟 5037 連接埠，請清除自訂通訊端設定並重新啟動：

```bash
unset ADB_SERVER_SOCKET ANDROID_ADB_SERVER_PORT
"$ADB" kill-server
ss -ltnp | grep ':5037' || true
"$ADB" start-server
```

若 `Operation not permitted` 只發生在容器或程式開發代理沙箱內，請改從主機終端機執行 ADB。請勿以 root 身分執行 ADB，也不要在截圖自動化腳本中加入全域 `adb kill-server`。

## 4. 安裝 Gradle 9.4.1 並建立 Wrapper

Android Studio Quail 本身使用 JBR 21.0.10，而 AGP 9.2 需要 JDK 17 以上及 Gradle 9.4.1。請讓 IDE 對這個既有專案使用隨附的執行環境：

1. 開啟 **File → Settings → Build, Execution, Deployment → Build Tools → Gradle**。
2. 在 **Gradle JDK** 或 **Daemon JVM criteria** 選擇 `GRADLE_LOCAL_JAVA_HOME`、隨附的 `jbr-21`，或偵測到的 JetBrains Runtime 21。
3. 請勿變更 `sourceCompatibility` 或 `targetCompatibility`；應用程式原始碼刻意維持 Java 17 相容。

若從終端機建置，請找出隨附的執行環境。標準 tarball 安裝通常位於 `/opt/android-studio/jbr`；若 Android Studio 安裝於其他位置，請調整路徑：

```bash
export JAVA_HOME="/opt/android-studio/jbr"
test -x "$JAVA_HOME/bin/javac" || {
  echo "請將 JAVA_HOME 設為 Android Studio 安裝目錄內的 jbr 目錄"
  exit 1
}
"$JAVA_HOME/bin/java" -version
"$JAVA_HOME/bin/javac" -version
```

專案的 `tools/java-env.sh` 已依序搜尋 `/opt/android-studio/jbr`、`/usr/local/android-studio/jbr`、`$HOME/android-studio/jbr`、`JAVA_HOME`、`PATH` 與系統 JDK 目錄。

本專案的 Android Gradle Plugin 需要 Gradle 9.4.1。Ubuntu 套件庫中的 Gradle 可能較舊，因此建議使用 SDKMAN 或 Gradle 官方發行版本。

使用 SDKMAN 安裝：

```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install gradle 9.4.1
gradle --version
```

只需建立一次專案 Wrapper：

```bash
gradle wrapper \
  --gradle-version 9.4.1 \
  --distribution-type bin

chmod +x gradlew
./gradlew --version
```

Wrapper 檔案應提交至版本控制，讓後續開發者不需要預先安裝系統 Gradle。Wrapper 第一次執行時會下載指定的 Gradle 發行版本。

建置兩種變體：

```bash
./gradlew :app:assembleDebug :app:assembleRelease
```

預期 Gradle 產物：

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release-unsigned.apk
```

Release APK 可保持未簽署，以執行編譯與來源集隔離驗證。正式發布建置需要另外安全管理正式簽署金鑰；請勿將金鑰或密碼提交至版本控制。

確認 Debug 專用自動化入口未進入 Release Manifest：

```bash
./gradlew :app:processReleaseMainManifest

mapfile -t RELEASE_MANIFESTS < <(
  find app/build/intermediates -type f -name AndroidManifest.xml -path '*release*'
)

if ((${#RELEASE_MANIFESTS[@]} == 0)); then
  echo "FAIL: 找不到合併後的 Release Manifest"
  exit 1
elif rg -n 'ScreenshotDemoActivity|SCREENSHOT' "${RELEASE_MANIFESTS[@]}"; then
  echo "FAIL: screenshot demo route found in release"
  exit 1
else
  echo "PASS: release has no screenshot demo route"
fi
```

## 5. 安裝並執行 ShellCheck

從 Ubuntu 套件庫安裝 ShellCheck：

```bash
sudo apt update
sudo apt install shellcheck
```

執行兩種 Shell 檢查：

```bash
shellcheck --version
shellcheck docs/store-listing/screenshots/capture.sh
bash -n docs/store-listing/screenshots/capture.sh
```

## 6. 完整驗證流程

安裝所有必要工具後，請執行：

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

並執行第 3 節的五個儀器測試套件。請在發行驗證紀錄中記下使用的 AVD 名稱、模擬器序號、測試結果及截圖尺寸。在 PNG 檔案實際存在且完成檢查前，請勿宣稱已成功產生截圖。

## 安全性與疑難排解

示範模式是選用功能。若不想使用 ADB，可點選 Debug 建置在啟動器新增的橘色「示範模式」圖示（英文為 Demo Mode），它會以裝置語言開啟含虛構測試資料的聊天室頁面。點選一般 Debug 圖示即可離開示範模式並恢復一般行為。模式狀態僅存在於處理程序中，因此強制停止應用程式也會停用示範模式。Release 建置不會合併 `src/debug/AndroidManifest.xml`、編譯 `src/debug/java` 或包含 `src/debug/res`，因此沒有「示範模式」圖示。

- **找不到 `adb`：** 設定 SDK 環境變數，或在 SDK Manager 安裝 Platform-Tools。
- **未授權／離線：** 等待 AVD 完成開機並檢查 `adb devices -l`，選擇狀態為 `device` 的模擬器。
- **多個裝置：** 傳入 `--serial`；腳本絕不會選用手機，也不會執行未指定目標的裝置指令。
- **AVD 已在執行：** `--avd` 會重複使用 AVD 名稱相符的唯一執行中模擬器。若有多個相符的執行個體，請明確傳入 `--serial`。
- **缺少 AVD：** 使用 Device Manager 建立，並以 `--avd` 傳入其完整名稱。
- **啟動逾時：** 增加 `--timeout`，檢查 KVM 權限與可用儲存空間，再查看 `/tmp/line-enhancer-emulator-emulator-PORT.log`。
- **語系不符：** 只使用文件列出的 `all`、`zh-TW` 或 `en-US`；語系只套用於隔離的示範處理程序，不會變更使用者偏好設定。
- **截圖驗證失敗：** 確認模擬器為直向且有足夠儲存空間。工具不會縮放或裁切截圖。

所有紀錄皆為虛構且僅存於本機。請勿以個人聯絡人、通知傾印資料、權杖、電話號碼或真實對話取代。截圖只能呈現應用程式已實作的功能。外框、說明文字或 Play 商店行銷圖片應在另一個標示清楚的處理步驟中製作。

## 官方參考資料

- [Android Studio 版本與 AGP 相容性](https://developer.android.com/studio/releases/)
- [Android Studio Quail 1 Patch 2 修正項目](https://developer.android.com/studio/releases/fixed-bugs/studio/2026.1.1)
- [建立及管理虛擬裝置](https://developer.android.com/studio/run/managing-avds)
- [AGP 9.2 相容性](https://developer.android.com/build/releases/agp-9-2-0-release-notes)
- [設定 Android 建置使用的 Java 版本](https://developer.android.com/build/jdks)
