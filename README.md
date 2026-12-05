# Ruffle Android Watch

A native Wear OS build of [Ruffle](https://ruffle.rs), the Flash/SWF player written in Rust, with a round-screen layout and a fix for a 32-bit Adreno GPU driver crash.

以 Rust 编写的 Flash/SWF 播放器 [Ruffle](https://ruffle.rs) 的原生 Wear OS 构建版，采用圆屏布局并修复了 32 位 Adreno GPU 驱动的崩溃问题。

以 Rust 編寫的 Flash/SWF 播放器 [Ruffle](https://ruffle.rs) 的原生 Wear OS 建置版，採用圓形螢幕版面並修復了 32 位元 Adreno GPU 驅動程式的當機問題。

---

## English

### About

This is a watch-oriented modified build of the official [`ruffle-rs/ruffle-android`](https://github.com/ruffle-rs/ruffle-android) project. It packages the Ruffle native runtime (`libruffle_android.so`) together with a small-screen Jetpack Compose interface, so you can open and play `.swf` files right on your wrist.

The build targets **32-bit ARM watches**, and includes the same graphics-driver crash fix needed to run reliably on their GPUs.

### Round-screen adaptation

The player layout is redesigned for circular displays: the video surface keeps a uniform 25dp inset on all four sides so the content is not clipped by the curved edge, while the current time and the menu button float at the top and bottom. The file browser is also tuned for the narrow watch screen. The watch hardware feature is declared as not required, so the APK can additionally be sideloaded onto phones and other devices.

### The 32-bit fix

On some 32-bit Adreno drivers (for example the OnePlus OPWWE231, AArch32, driver version `0676.71`), the driver internally treats the OpenGL shader source and object labels as NUL-terminated C strings (`strlcpy`), even though `glShaderSource` is given an explicit length. The Rust `&str` backing buffer is not NUL-terminated, so the driver reads past the end of the allocation and eventually faults on an unmapped page, crashing the app.

The fix, applied through Cargo's `[patch.crates-io]`, uses locally vendored copies of:

- **`glow`** — NUL-terminates shader source and object labels before passing them to the GL driver, with a safe fallback to the explicit-length path when a string contains an interior NUL.
- **`wgpu-hal`** — kept in lockstep so the patched graphics stack is used consistently.

### Features

- Play local `.swf` files through the watch-optimized file browser, or open/share a SWF from another app.
- Load content by entering or pasting a URL.
- Touch input, on-screen context menu, and a custom on-screen keyboard.
- Hardware-accelerated rendering via `wgpu`, with scaling and letterboxing adjusted for round screens.
- Audio through the direct AAudio (`ndk-audio`) backend.

### Package information

- Application label: **Ruffle**
- Application ID: `com.ricklou.ruffle.watch`
- Version: `1.0.0` (versionCode `1`)
- ABI: `armeabi-v7a` only (32-bit ARM)
- minSdk 26, targetSdk 34

### If file access cannot be granted

If you cannot grant file access, the grant fails, or the permission is lost again later (some Wear OS ROMs reset it periodically), run the following commands through `adb shell`:

```bash
adb shell pm disable com.google.android.wearable.frameworkpackagestubs
adb shell appops set com.ricklou.ruffle.watch 87 allow
adb shell appops set com.ricklou.ruffle.watch 92 allow
adb shell appops set com.ricklou.ruffle.watch 59 allow
adb shell appops set com.ricklou.ruffle.watch 60 allow
adb shell appops set com.ricklou.ruffle.watch 97 ignore
adb shell appops set com.ricklou.ruffle.watch 98 ignore
```

### Building from source

The full Rust source is included, and all dependencies are vendored under `third_party/` and `vendor/`, so the native library can be rebuilt offline.

Requirements: Android Studio with the Platform SDK and NDK, JDK 17, Rust with `cargo-ndk`, and the `armv7-linux-androideabi` target. Then run:

```sh
./gradlew assembleDebug
```

Release signing is optional and read from a non-committed `keystore.properties` file (see `keystore.properties.example`). If that file is absent, release builds are simply left unsigned.

### License

Ruffle is dual-licensed under either the [MIT License](https://opensource.org/licenses/MIT) or the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0), at your option. See `LICENSE.md` for details. Third-party dependencies retain their own licenses.

This is an unofficial, modified build and is not affiliated with or endorsed by the Ruffle project. "Ruffle" and its logo are trademarks of their respective owners.

---

## 简体中文

### 简介

这是面向手表的官方 [`ruffle-rs/ruffle-android`](https://github.com/ruffle-rs/ruffle-android) 项目修改构建版。它将 Ruffle 原生运行时（`libruffle_android.so`）与适配小屏的 Jetpack Compose 界面打包在一起，可直接在手表上打开并播放 `.swf` 文件。

本构建面向 **32 位 ARM 手表**，并包含使其在这些 GPU 上稳定运行所需的同一套图形驱动崩溃修复。

### 圆屏适配

播放器界面针对圆形屏幕重新设计：视频区域四周统一保留 25dp 内边距，避免内容被弧形边缘裁切，当前时间和菜单按钮则悬浮在顶部和底部。文件浏览器也针对窄小的手表屏幕做了调整。手表硬件特性声明为非必需，因此该 APK 也可侧载到手机等其他设备。

### 32 位修复原理

在部分 32 位 Adreno 驱动上（例如一加 OPWWE231，AArch32，驱动版本 `0676.71`），驱动内部会把 OpenGL 着色器源码和对象标签当作以 NUL 结尾的 C 字符串（`strlcpy`）处理，即使 `glShaderSource` 已经传入了显式长度。而 Rust 的 `&str` 后备缓冲区并非以 NUL 结尾，于是驱动会越过分配内存的末尾继续读取，最终访问到未映射的内存页而导致应用崩溃。

修复通过 Cargo 的 `[patch.crates-io]` 实现，使用本地 vendored 的：

- **`glow`**：在把着色器源码和对象标签传给 GL 驱动前为其添加 NUL 终止符；当字符串内部含 NUL 时，安全回退到显式长度路径。
- **`wgpu-hal`**：保持版本一致，确保整套图形栈统一使用补丁版本。

### 功能特性

- 通过适配手表的文件浏览器播放本地 `.swf`，或从其他应用打开/分享 SWF。
- 输入或粘贴网址即可加载内容。
- 触摸输入、屏幕上下文菜单，以及自定义屏幕键盘。
- 基于 `wgpu` 的硬件加速渲染，针对圆屏调整缩放与留黑边。
- 通过直接的 AAudio（`ndk-audio`）后端输出音频。

### 包信息

- 应用名称：**Ruffle**
- 应用包名：`com.ricklou.ruffle.watch`
- 版本：`1.0.0`（versionCode `1`）
- ABI：仅 `armeabi-v7a`（32 位 ARM）
- minSdk 26，targetSdk 34

### 无法授权文件访问时

如果无法授权文件访问、授权失败，或授权后又定时丢失（部分 Wear OS 系统会周期性重置权限），请通过 `adb shell` 执行以下命令：

```bash
adb shell pm disable com.google.android.wearable.frameworkpackagestubs
adb shell appops set com.ricklou.ruffle.watch 87 allow
adb shell appops set com.ricklou.ruffle.watch 92 allow
adb shell appops set com.ricklou.ruffle.watch 59 allow
adb shell appops set com.ricklou.ruffle.watch 60 allow
adb shell appops set com.ricklou.ruffle.watch 97 ignore
adb shell appops set com.ricklou.ruffle.watch 98 ignore
```

### 从源码构建

工程包含完整 Rust 源码，所有依赖均已 vendored 到 `third_party/` 与 `vendor/` 目录，可离线重新编译原生库。

环境要求：装有 Platform SDK 与 NDK 的 Android Studio、JDK 17、带 `cargo-ndk` 的 Rust，以及 `armv7-linux-androideabi` 目标。然后执行：

```sh
./gradlew assembleDebug
```

Release 签名为可选项，从不提交的 `keystore.properties` 文件读取（见 `keystore.properties.example`）。若该文件不存在，release 构建将不签名。

### 许可证

Ruffle 采用双许可，你可以选择 [MIT 许可证](https://opensource.org/licenses/MIT) 或 [Apache 许可证 2.0](https://www.apache.org/licenses/LICENSE-2.0)。详见 `LICENSE.md`。第三方依赖保留其各自的许可证。

这是一个非官方修改版，与 Ruffle 项目无关联、也未获其背书。“Ruffle”及其标志为其各自所有者的商标。

---

## 繁體中文

### 簡介

這是面向手錶的官方 [`ruffle-rs/ruffle-android`](https://github.com/ruffle-rs/ruffle-android) 專案修改建置版。它將 Ruffle 原生執行階段（`libruffle_android.so`）與適配小螢幕的 Jetpack Compose 介面打包在一起，可直接在手錶上開啟並播放 `.swf` 檔案。

本建置面向 **32 位元 ARM 手錶**，並包含使其在這些 GPU 上穩定執行所需的同一套圖形驅動程式當機修復。

### 圓形螢幕適配

播放器版面針對圓形顯示器重新設計：影片區域四周統一保留 25dp 內邊距，避免內容被弧形邊緣裁切，目前時間與選單按鈕則懸浮在頂部與底部。檔案瀏覽器也針對窄小的手錶螢幕做了調整。手錶硬體特性宣告為非必要，因此該 APK 也可側載到手機等其他裝置。

### 32 位元修復原理

在部分 32 位元 Adreno 驅動程式上（例如 OnePlus OPWWE231，AArch32，驅動程式版本 `0676.71`），驅動程式內部會把 OpenGL 著色器原始碼與物件標籤當作以 NUL 結尾的 C 字串（`strlcpy`）處理，即使 `glShaderSource` 已經傳入了明確長度。而 Rust 的 `&str` 後備緩衝區並非以 NUL 結尾，於是驅動程式會越過配置記憶體的結尾繼續讀取，最終存取到未對應的記憶體頁而導致應用程式當機。

修復透過 Cargo 的 `[patch.crates-io]` 實作，使用本機 vendored 的：

- **`glow`**：在把著色器原始碼與物件標籤傳給 GL 驅動程式前加上 NUL 結尾字元；當字串內部含 NUL 時，安全回退到明確長度路徑。
- **`wgpu-hal`**：保持版本一致，確保整套圖形堆疊統一使用修復版本。

### 功能特色

- 透過適配手錶的檔案瀏覽器播放本機 `.swf`，或從其他應用程式開啟/分享 SWF。
- 輸入或貼上網址即可載入內容。
- 觸控輸入、螢幕內容選單，以及自訂螢幕鍵盤。
- 以 `wgpu` 進行硬體加速渲染，針對圓形螢幕調整縮放與黑邊。
- 透過直接的 AAudio（`ndk-audio`）後端輸出音訊。

### 套件資訊

- 應用程式名稱：**Ruffle**
- 應用程式套件名：`com.ricklou.ruffle.watch`
- 版本：`1.0.0`（versionCode `1`）
- ABI：僅 `armeabi-v7a`（32 位元 ARM）
- minSdk 26，targetSdk 34

### 無法授權檔案存取時

如果無法授權檔案存取、授權失敗，或授權後又定時遺失（部分 Wear OS 系統會週期性重設權限），請透過 `adb shell` 執行下列指令：

```bash
adb shell pm disable com.google.android.wearable.frameworkpackagestubs
adb shell appops set com.ricklou.ruffle.watch 87 allow
adb shell appops set com.ricklou.ruffle.watch 92 allow
adb shell appops set com.ricklou.ruffle.watch 59 allow
adb shell appops set com.ricklou.ruffle.watch 60 allow
adb shell appops set com.ricklou.ruffle.watch 97 ignore
adb shell appops set com.ricklou.ruffle.watch 98 ignore
```

### 從原始碼建置

專案包含完整 Rust 原始碼，所有相依套件皆已 vendored 到 `third_party/` 與 `vendor/` 目錄，可離線重新編譯原生函式庫。

環境需求：安裝了 Platform SDK 與 NDK 的 Android Studio、JDK 17、帶有 `cargo-ndk` 的 Rust，以及 `armv7-linux-androideabi` 目標。然後執行：

```sh
./gradlew assembleDebug
```

Release 簽章為選用項目，從不會提交的 `keystore.properties` 檔案讀取（見 `keystore.properties.example`）。若該檔案不存在，release 建置將不會簽章。

### 授權

Ruffle 採用雙重授權，你可以選擇 [MIT 授權條款](https://opensource.org/licenses/MIT) 或 [Apache 授權條款 2.0](https://www.apache.org/licenses/LICENSE-2.0)。詳見 `LICENSE.md`。第三方相依套件保留其各自的授權。

這是一個非官方修改版，與 Ruffle 專案無關聯、也未獲其背書。「Ruffle」及其標誌為其各自擁有者的商標。

---

## Donate

**English:** If you would like to donate to me:

**简体中文：** 如果你想捐赠支持我：

**繁體中文：** 如果你想捐贈支持我：

- USDT (BEP20): `0xf411865df639a6c39ba628856c4b193a3f7779a0`
- USDT (TRC20): `TCcHxQaE9As3a2nUBPYXXgue4HsPeHot8s`
- USDT (ERC20): `0xf411865df639a6c39ba628856c4b193a3f7779a0`
- HKD (FPS): Bank `930 EPAYLINKS TECHNOLOGY CO., LIMITED`; Account `ricklou2@outlook.com`
