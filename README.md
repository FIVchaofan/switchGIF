# 原速 GIF · Android

把手机里的短视频截一段，生成 GIF。**默认原速**，也可以选择 0.5×–2.0× 加快或减慢。

v1.3 起，作品库不再只管理 GIF：**GIF、图片、视频**都可以导入同一个私密多媒体库，支持按名称搜索、文件夹、重命名、移动、分享和删除。默认情况下，相册和图库看不到这些文件；只有主动分享，或点「保存到手机」明确导出时，文件才会以原格式离开应用。

v1.5 起，别的应用（微信、相册、文件管理器等）分享视频时，分享面板里可以直接选「存入原速GIF」：视频被复制进私密作品库统一管理，文件不落到相册。

**安装包：[原速GIF.apk](原速GIF.apk)**（v1.5.0，约 15.5 MB，Android 10+）

![首页](docs/android-home.png)

- 默认 `1.0×` 原速，可选 `0.5× / 0.75× / 1.0× / 1.5× / 2.0×`。
- 可开启「限制 1MB 内」，自动降低分辨率/帧率/颜色数，保留完整时长。
- 转换完成自动保存到私密作品库。
- 私密多媒体库：GIF / 图片 / 视频统一管理，支持搜索和文件夹。
- 选视频、导入图片/GIF/视频使用系统**照片选择器**，并按格式筛选，不再打开文件管理器。
- 作品库支持**一次导入多个**照片/GIF/视频。
- 结果页和单个作品预览页都有「保存到手机」，点了才会写入相册。
- 作品库支持**导入**：复制到应用内部，原文件从相册删除也不影响。
- 支持**接收其它应用分享的视频**：分享面板选「存入原速GIF」即复制入库，接收后自动打开作品库。
- 重命名、移动、分享、删除、预览。

## 安装

1. 把 `原速GIF.apk` 传到 Android 手机。
2. 点击安装，按系统提示允许“安装未知应用”。
3. 打开「原速 GIF」。

APK **没有申请 INTERNET、相册读取或存储权限**，页面、FFmpeg WASM 引擎和作品文件全部在应用内部。

## 版本归档与回退

每个版本的 APK 都保留在 [`releases/`](releases/RELEASES.md)，根目录的 `原速GIF.apk` 只是当前最新版的快捷副本，**不要用它回退**。

| 版本 | APK | 说明 |
| --- | --- | --- |
| v1.0.0 | [YuansuGIF-v1.0.0.apk](releases/v1.0.0/YuansuGIF-v1.0.0.apk) | 首版；保存到相册 |
| v1.1.0 | [YuansuGIF-v1.1.0.apk](releases/v1.1.0/YuansuGIF-v1.1.0.apk) | 私密作品库；重命名/分享/删除 |
| v1.2.0 | [YuansuGIF-v1.2.0.apk](releases/v1.2.0/YuansuGIF-v1.2.0.apk) | 保存到手机；导入 GIF；0.5×–2.0× 变速 |
| v1.3.0 | [YuansuGIF-v1.3.0.apk](releases/v1.3.0/YuansuGIF-v1.3.0.apk) | 私密多媒体库；图片/视频导入；搜索；文件夹；大小预估修正 |
| v1.3.1 | [YuansuGIF-v1.3.1.apk](releases/v1.3.1/YuansuGIF-v1.3.1.apk) | 修复视频卡片缩略图点击预览 |
| v1.3.2 | [YuansuGIF-v1.3.2.apk](releases/v1.3.2/YuansuGIF-v1.3.2.apk) | 视频/图片改用系统照片选择器，按格式筛选 |
| v1.3.3 | [YuansuGIF-v1.3.3.apk](releases/v1.3.3/YuansuGIF-v1.3.3.apk) | 视频改用原生播放器；本地视频自动播放，去掉转圈 |
| v1.3.4 | [YuansuGIF-v1.3.4.apk](releases/v1.3.4/YuansuGIF-v1.3.4.apk) | 内置开源 IjkPlayer，不调用系统播放器 |
| v1.3.5 | [YuansuGIF-v1.3.5.apk](releases/v1.3.5/YuansuGIF-v1.3.5.apk) | 修复播放器画面畸变，按原始比例居中 |
| v1.4.0 | [YuansuGIF-v1.4.0.apk](releases/v1.4.0/YuansuGIF-v1.4.0.apk) | 1MB 限制压缩；批量导入；照片选择器视频修复 |
| v1.5.0 | [YuansuGIF-v1.5.0.apk](releases/v1.5.0/YuansuGIF-v1.5.0.apk) | 接收其它应用分享的视频入库；重复投递去重 |

每个版本目录都有 `version.json`、`SHA256.txt` 和 `RELEASE_NOTES.md`。

**回退时注意：**

1. 优先直接覆盖安装旧版 APK。
2. 如果系统提示版本降级，可用 `adb install -r -d YuansuGIF-v1.0.0.apk`；或者卸载新版再安装。
3. **卸载会删除应用内部作品库里的 GIF**，回退前先把需要的作品分享出去。
4. 旧版 v1.0.0 会默认把 GIF 写入相册；v1.1.0 默认不写，v1.2.0 起只有主动点「保存到手机」才写。

新版本构建会自动归档，且**同一个版本号如果内容不同会被拒绝覆盖**，必须先修改 `android:versionCode` 和 `android:versionName`。

## 使用

1. 点首页大按钮，从相册或文件中选择视频（MP4 / MOV / WebM）。
2. 拖动时间轴两端的黄色手柄截取片段；「试看所选片段」可循环预览。
3. 选择播放速度、帧率、宽度、色彩数和是否循环。默认 `1.0×` 原速。
4. 点底部「生成 GIF」。
5. 生成完成后会**自动保存到作品库**。结果页可以：
   - 打开作品库；
   - **保存到手机**（明确导出到相册）；
   - 分享；
   - 再转一次。
6. 在作品库点「导入」可以把手机里已有的 GIF、图片或视频复制进来管理；导入后原文件可以从相册删除，不影响作品库。
7. 用顶部搜索框按名称查找；用「文件夹」整理作品，作品可以移动到不同文件夹。
8. 在别的应用里看到想收下的视频时，点「分享」→「存入原速GIF」，视频直接进作品库。

### 接收其它应用分享的视频

- 分享面板里会出现「存入原速GIF」（对应 `ACTION_SEND` / `ACTION_SEND_MULTIPLE`，只筛选 `video/*`）。
- 从文件管理器或下载列表里「用其它应用打开」视频时，也能选「用原速GIF打开」（`ACTION_VIEW`）。
- 收到后**复制**一份到应用内部作品库，不是移动、也不是引用：原应用里的文件仍在，之后删掉也不影响库里的副本。
- 应用没打开时会被直接拉起；已经在后台时走 `onNewIntent`，用原任务接收，不会弹出第二个窗口。
- 接收完成会自动打开「我的作品」并提示「已接收 N 个作品，已加入作品库」；条目按修改时间排在最前面。
- 文件名沿用分享方给的显示名（例如 `VID_20261211_143000.mp4`）；重名自动变成 `名字 (1).mp4`，不覆盖已有作品。
- 如果系统把同一个分享 Intent 又投递一次（退出后重新进入该任务时会遇到），60 秒内的同一批 URI 会被忽略，不会重复入库。
- 分享方没有授予读取权限时，会提示「无法读取这个视频（分享方没有授予读取权限），请重新分享一次」。

### 选择器

- 转 GIF 选择视频时，使用系统**照片选择器**（Android 13+ `ACTION_PICK_IMAGES`），只显示视频。
- 作品库「导入」会先选类型：
  - **照片 / GIF**：只显示图片格式，包含 JPG、PNG、WebP、GIF；
  - **视频**：只显示视频格式，包含 MP4、MOV、WebM 等。
- Android 10–12 没有系统照片选择器时，回退到系统相册选择器，仍然不打开文件管理器。
- 不再使用 `ACTION_OPEN_DOCUMENT` 文件选择器。

### 视频播放

- 编辑页本地源视频：加载完成后静音自动播放，避免一直停在加载转圈；可点「试看所选片段」重新播放选中范围。
- 作品库视频：预览页显示首帧封面和「播放视频」按钮，点击后打开**应用内置的开源 IjkPlayer**，控制条由应用自己绘制，不启动系统播放器、不跳出应用。
- 播放器按视频原始宽高比计算 TextureView 布局尺寸并居中显示，不会再把横屏/竖屏视频拉伸变形。
- 作品库视频不再依赖 WebView 的自定义 HTTPS Range，因此大文件（几十 MB）不会再出现无法播放/一直转圈。

| 输出设置 | 结果 |
| --- | --- |
| ![输出设置](docs/android-speed.png) | ![结果页](docs/android-result.png) |

### 播放速度

- `1.0×` 保持原片速度；`0.5×` 变慢，`2.0×` 变快。
- 片段按倍速重新计时：输出时长 ≈ 片段时长 ÷ 倍速。
- 例如 5.00 秒片段：
  - `2.0×` → 约 2.50 秒；
  - `0.5×` → 10.00 秒；
  - `1.5×` → 约 3.33 秒。
- 慢放会让 GIF 变长、文件更大；如果太大，可以减少片段长度、降低帧率或宽度。

## 私密作品库

点右上角「作品」进入。库里可以放 GIF、图片和视频，每个作品都可以：

- **预览**：点击缩略图查看；视频先显示首帧封面，点击「播放视频」用内置 IjkPlayer 播放。
- **重命名**：只改应用内部的文件名和扩展名，不会产生相册副本。
- **移动**：把作品放进不同文件夹；文件夹是应用内虚拟目录。
- **分享**：通过只读 ContentProvider 临时授权给目标应用，按原格式发送（`image/gif`、`image/jpeg`、`video/mp4` 等），不会进入你的相册。
- **保存到手机**：明确复制一份到系统相册（图片/GIF 到 `Pictures/原速GIF`，视频到 `Movies/原速GIF`）；应用内部原件仍然保留。
- **删除**：二次确认后从应用内部永久删除。
- **搜索**：按文件名搜索，覆盖全部文件夹。
- **文件夹**：新建、重命名、删除文件夹；删除文件夹时里面的作品会移回「全部作品」，不会删除文件。
- **导入**：从系统照片选择器选 GIF、图片或视频，支持一次选择多个；复制进作品库后，删除相册里的原文件不会影响副本。
- **接收分享**：在别的应用里分享视频并选择「存入原速GIF」，视频会被复制进作品库；接收后自动打开作品库。

![作品库](docs/android-library.png)

![导入作品](docs/android-import.png)

![内置播放器](docs/android-video.png)

![重命名](docs/android-rename.png)

### 隐私设计

- 转换和导入的 GIF、图片、视频默认存放在应用内部目录：`/data/data/com.yuansu.gif/files/gifs/`。
- 默认不写入 MediaStore，也不写入 `Pictures/`、`DCIM/` 等公共目录；相册、图库扫描不到。
- 只有用户主动点「保存到手机」时，才通过 MediaStore 在 `Pictures/原速GIF`（图片/GIF）或 `Movies/原速GIF`（视频）写一份**相册副本**。
- 相册副本和应用内原件互不影响：删除相册里的副本，作品库仍在；删除作品库里的原件，也不会删除已经导出的相册副本。
- 分享时使用 `content://com.yuansu.gif.files/file/<name>` 临时 URI，只授予接收方读取这一份文件；MIME 按原格式返回。
- **导入是复制**：应用读取你选择的文件并写入自己的内部目录，之后原文件删除、移动都不影响副本。
- **接收分享也是复制**：分享过来的视频用分享方授予的临时读权限读一次，写入作品库，不会写入相册，也不会持有原文件引用。
- 视频缩略图单独生成在内部 `.thumbs/`，同样不进入相册。
- 没有 `INTERNET` 权限；没有 `READ_MEDIA_*`、`WRITE_EXTERNAL_STORAGE` 等相册权限。保存到相册使用 Android 10+ 的 MediaStore 自己写入，不需要存储权限。
- `allowBackup=false`，作品不会进入云备份。
- **卸载应用会删除作品库里的所有文件**，需要保留的作品请先分享或保存到手机。

> 旧版本（v1.0）曾把 GIF 保存到 `Pictures/原速GIF`。v1.1 不会自动删除这些历史文件；如果你需要清理，可以在系统相册或文件管理器里手动删除该文件夹。v1.2 起默认不再写相册，只有主动「保存到手机」才写。

## 速度实现

播放速度在 FFmpeg 滤镜里通过 `setpts=PTS/<speed>` 改变时间戳，再做 `fps`、缩放和两遍调色板编码：

- `1.0×` 不插入 `setpts`，保持原时间戳。
- `2.0×` → `setpts=PTS/2`，输出时长减半。
- `0.5×` → `setpts=PTS/0.5`，输出时长加倍。
- GIF 帧率仍按设置写入；速度通过帧数和时间戳体现，不改变音视频同步（GIF 无音频）。
- 结果页会显示实际时长和按倍速计算的预期时长，偏差超过一帧会标黄提示。

Android 14 模拟器实测（5.00 秒源片段，20fps，640×360）：

| 倍速 | 预期 | 实际 |
| --- | --- | --- |
| 0.5× | 10.00s | **10.00s** |
| 1.0× | 5.00s | **5.00s** |
| 1.5× | 3.33s | **3.35s** |
| 2.0× | 2.50s | **2.50s** |

### 预估大小

v1.3 修正了输出大小预估：按分辨率、帧率、输出时长、调色板数量、倍速和 GIF 帧间压缩做校准，显示为区间而不是过窄的单值。

- 5 秒 640×360 / 20fps 的测试片段：预估 **2.0–2.9 MB**，实际约 **2.4 MB**。
- 估算仍会受画面复杂度、运动幅度和色彩数量影响；结果页显示的是生成后的**实际大小**。
- 慢放会增加帧数和体积，建议缩短片段或降低帧率/宽度。

### 限制 1MB 内

输出设置里打开「限制 1MB 内」后：

- 首次仍按当前分辨率/帧率编码；超过 1MB 自动降低分辨率、帧率和颜色数重试，最多 5 次。
- 保留完整片段时长，不会为了压缩偷偷截断。
- 实测 5 秒 640×360 视频输出 **824KB**（435×245 / 14fps），时长仍是 5.00 秒。
- 极端长片段/高复杂度画面如果 5 次后仍超过 1MB，会提示缩短片段，不会输出超限文件。

## 限制

- 单个视频最长 **30 秒**、最大 **120 MB**。
- 输出宽度上限 **1080**；默认 640，竖屏默认 480。
- 慢放会成倍增加 GIF 时长和体积（`0.5×` 最长可到 60 秒），建议缩短片段或降低帧率/宽度。
- 生成时在应用内运行 FFmpeg WASM；5 秒 640×360 片段在模拟器上约 10 秒完成，真机速度会有差异。
- 预览依赖系统 WebView 的编解码能力；如果某种视频无法预览，建议先转成 H.264 MP4。
- 导入使用系统照片选择器；视频缩略图依赖系统解码器，个别编码可能只显示占位，但播放会交给内置 IjkPlayer。
- 文件夹目前是**单层**虚拟文件夹，不支持文件夹嵌套。
- 接收分享目前只对外声明 `video/*`：分享图片/GIF 时不会出现「存入原速GIF」入口（图片/GIF 仍可通过作品库「导入」加入）。
- 分享方必须授予读取权限（正常分享都会授予）；个别应用分享 `application/octet-stream` 类型的视频不会出现在分享入口里。
- GIF 本身没有音频；视频在应用内预览时有声音。

## 技术实现

- **Android 壳**：`android/app/src/com/yuansu/gif/`
  - `MainActivity.java`：单 Activity、WebView、本地 HTTPS 资源拦截、照片选择器、返回键、启动 loading 层，以及保存到相册、导入、文件夹等桥接方法；同时负责接收其它应用分享/打开的视频（`ACTION_SEND`、`ACTION_SEND_MULTIPLE`、`ACTION_VIEW`），在临时读权限有效期内复制进作品库，并通过 `window.onExternalMediaImported` 通知页面刷新。
  - `VideoPlayerActivity.java`：内置开源 **IjkPlayer**（Bilibili，LGPL/GPL）播放私密库视频，使用 `TextureView` + 自定义控制条，不调用系统播放器应用。
  - `GifStore.java`：私密多媒体库的保存、列出、重命名、删除、导入复制、类型识别、视频缩略图，以及虚拟文件夹的持久化。底层文件仍是扁平存储在 `filesDir/gifs`，文件夹只存在应用元数据里。
  - `libs/ijkplayer.jar`、`jniLibs/`：IjkPlayer Java API 和三套 ABI 的 native 库；许可证见 `THIRD_PARTY_NOTICES.md`。
  - `GifFileProvider.java`：只读 ContentProvider，分享/预览时临时授权单个文件，并按扩展名返回原格式 MIME。
  - `GifGalleryExporter.java`：只有用户点「保存到手机」时，才通过 MediaStore 复制一份到公共相册/视频目录。
- **界面与转换**：`android/app/assets/web/`
  - `android.js`：本地文件读取、时间轴、速度设置、两遍调色板转换、GIF 时长解析、保存分片、多媒体库、搜索、文件夹、导入/导出桥接调用。
  - `ffmpeg/`：`@ffmpeg/ffmpeg` + `@ffmpeg/core` 单线程 WASM（约 32 MB）。
  - 转换采用两遍：`palettegen` 生成调色板，再用 `paletteuse` 编码 GIF，避免长片段一次性缓存所有帧。
- **存储**：`filesDir/gifs` 内部存储，不自动进入媒体库；视频缩略图在 `.thumbs/`；卸载即删除。显式「保存到手机」才会生成相册副本。

## 从源码构建 APK

构建不依赖 Gradle/AGP，直接用 Android SDK 工具链：

- JDK 17
- Android SDK Build-Tools 34（`aapt2`、`d8`、`zipalign`、`apksigner`）
- Android Platform 35 的 `android.jar`

默认工具链目录为 `D:\android-toolchain`：

```
D:\android-toolchain\
  jdk\jdk-17.0.2\
  build-tools\android-14\        # Build-Tools 34
  platform\android-35\android.jar
```

执行：

```powershell
powershell -ExecutionPolicy Bypass -File android/build-apk.ps1
```

生成 `android/out/app-release.apk`，同时自动归档到 `releases/v<versionName>/`。如果工具链在别处：

```powershell
powershell -ExecutionPolicy Bypass -File android/build-apk.ps1 -Toolchain "E:\android-toolchain"
```

**发布新版本前必须先修改** `android/app/AndroidManifest.xml` 里的 `versionCode`（递增）和 `versionName`。构建脚本发现同一版本号已有不同 APK 时会直接报错，避免覆盖历史版本。构建完成后，再在 `releases/RELEASES.md` 和 `releases/index.json` 补上这一版的记录与说明。

首次构建会在 `android/keystore/yuansu-gif.jks` 生成签名密钥；后续升级请保留这个文件。要发布到应用商店，请换成你自己的签名密钥。

内置播放器及第三方组件许可证见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 目录

```
原速GIF.apk                  当前最新版快捷副本
releases/                     所有历史版本（不要覆盖）
  v1.0.0/
  v1.1.0/
  v1.2.0/
  v1.3.0/
  v1.3.1/
  v1.3.2/
  v1.3.3/
  v1.3.4/
  v1.3.5/
  v1.4.0/
  v1.5.0/
  RELEASES.md                 版本表与回退说明
android/
  app/
    AndroidManifest.xml
    src/com/yuansu/gif/
      MainActivity.java
      GifStore.java
      GifFileProvider.java
      GifGalleryExporter.java
    res/                      图标、主题、字符串
    libs/ijkplayer.jar        内置开源 IjkPlayer Java API
    jniLibs/                  IjkPlayer native 库（arm64-v8a / armeabi-v7a / x86_64）
    assets/web/
      index.html
      styles.css
      android.css
      android.js
      ffmpeg/                 FFmpeg WASM 引擎
  build-apk.ps1               无 Gradle 构建脚本（自动归档）
  add_dex.py                  打包 classes.dex
  make_icons.py               生成 mipmap 图标
  keystore/                   本地签名密钥
docs/                         截图与图标
```

## 已验证

在 Android 14（API 34）x86_64 模拟器上：

- 安装、启动、打开系统文件选择器、选择 MP4。
- 触摸拖动时间轴，片段时长同步更新。
- WebView 内运行 FFmpeg WASM，生成 20fps / 640×360 的 GIF。
- 默认 `1.0×` 生成 5.00s GIF；`2.0×` 生成 2.50s；`0.5×` 生成 10.00s；`1.5×` 生成 3.35s（预期 3.33s）。
- 预估大小：5 秒 1.0× 显示 2.0–2.9 MB，实际 2.4 MB。
- 开启「限制 1MB 内」：5 秒视频输出 824KB，435×245、14fps、5.00 秒。
- 照片选择器支持多选；一次选择 2 张图片后作品库数量增加 2。
- 照片选择器视频会先复制到应用缓存再传入 WebView，解决转换时读取权限失败。
- 生成后自动保存到 `/data/data/com.yuansu.gif/files/gifs/`；`Pictures/原速GIF` 默认不出现新文件。
- 结果页和预览页「保存到手机」→ GIF/图片进 `Pictures/原速GIF`，视频进 `Movies/原速GIF`；应用内部原件仍在。
- 「导入」支持 JPG/PNG 等图片、MP4 等视频、GIF；导入后删除相册里的原文件，作品库副本仍可预览/分享。
- 私密库同时列出 GIF、图片、视频；视频卡片有首帧缩略图，预览页点「播放视频」由内置 IjkPlayer 播放。
- 视频预览不再走 WebView 自定义 Range；大视频通过内置 IjkPlayer 的 native FFmpeg/MediaCodec 播放。
- 本地源视频选中后静音自动播放，不再停在加载转圈。
- 搜索按名称过滤全部文件夹；新建、重命名、删除文件夹；移动作品；重启应用后文件夹关系仍在。
- 作品库重命名、分享（Android Sharesheet，原格式 MIME）、删除均正常。
- 「导入」改为照片选择器：图片/GIF 和视频分开选择，分别按 `image/*`、`video/*` 过滤；不再打开文件管理器。
- 转 GIF 选择视频同样走照片选择器，只显示视频；Android 14 上确认打开 `PhotoPickerActivity`。
- 应用没有 `INTERNET` / 相册读取 / 存储权限，仍可完整离线转换、导入、预览和分享。
- 在小米 13（Android 16）上验证 v1.5.0：
  - 分享面板里出现「存入原速GIF」；冷启动分享 1.8MB 视频，作品库自动打开、条目 +1、缩略图正常。
  - 应用在前台时分享 16MB 视频，走 `onNewIntent` 接收，作品库就地刷新、条目 +1。
  - 退出应用后重新进入同一任务（系统重放分享 Intent），作品库条目数不变，未产生重复。
  - 分享的条目保留原文件名与原始大小，删除相册原文件后作品库副本仍可预览/分享。
- APK 为 v1.5.0（versionCode 11），可直接覆盖安装 v1.4.0。




