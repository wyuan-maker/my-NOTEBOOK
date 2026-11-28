# My Notebook

面向 Android 平板的手写笔记应用，离线优先、轻量免费。
A free, lightweight, offline-first handwriting notebook for Android tablets.

> 针对联想小新 Pad（Lenovo Xiaoxin Pad）优化，适用于任何 Android 8.0+ 平板。
> Optimized for Lenovo Xiaoxin Pad, works on any Android 8.0+ tablet.

---

## 功能 / Features

### 书写 / Writing

- 钢笔、荧光笔、橡皮三种工具，6 色调色板，笔宽与橡皮大小可调。
  Pen, highlighter and eraser with a 6-color palette and adjustable stroke/eraser size.
- 标准 595 × 842 页面坐标系，旋转平板后笔迹仍落在页面同一位置。
  Standardized 595 × 842 page coordinates keep strokes in place when the tablet rotates.
- 压力感应渲染，抬笔即保存。
  Pressure-aware rendering with save-on-lift.
- 局部擦除，随橡皮路径实时预览。
  Segment eraser with a live preview along the eraser path.
- 撤销 / 重做。
  Undo and redo.

### 页面 / Pages

- 连续纵向滚动，多页笔记，新页自动定位。
  Continuous vertical scrolling across multiple pages, with auto-scroll to new pages.
- 页面全览：每页显示真实笔迹缩略图，点击跳转。
  Page overview with real stroke thumbnails; tap to jump.
- 4 种纸张：空白 / 横线 × 普通 / 护眼。
  Four paper modes: blank or ruled, in normal or eye-care tone.

### 输入与防误触 / Input & Palm Rejection

- 手写笔优先的输入状态机：笔迹由画布独立消费，手指滚动与书写职责分离。
  Stylus-first input state machine: the canvas owns ink events, while finger scrolling is handled separately.
- 防掌触：手写笔活动期间及抬笔后的冷却窗口内忽略手指触摸。
  Palm rejection ignores finger touches while the stylus is active and during a short cooldown after lift.
- 边缘保护：页面边缘区域不响应书写，减少误触。
  Edge guards suppress writing near page borders to reduce accidental marks.

### 管理 / Organization

- 笔记列表、分类管理与筛选。
  Note list with folder management and filtering.
- 关键词搜索（标题、分类、文本与识别字段）。
  Keyword search over titles, folders, text and recognition fields.
- 离线 Room 数据库，无需网络。
  Offline Room database, no network required.

---

## 当前状态 / Status

版本 0.1.0，编辑器可靠性阶段已完成并冻结。
Version 0.1.0 — the editor reliability milestone is complete and frozen.

已验证 / Verified:

- `assembleDebug`：通过 / passing
- `testDebugUnitTest`：12 个测试通过 / 12 tests passing
- `lintDebug`：0 errors

规划中 / Roadmap:

- 套索选择与选中笔迹的完整批量操作。
  Lasso selection and full batch actions for selected strokes.
- 页面删除后的排序与恢复。
  Page reordering and recovery after deletion.
- 整条笔迹擦除。
  Whole-stroke erasing.
- SQLite FTS5 与手写识别索引。
  SQLite FTS5 and handwriting recognition index.
- PDF 导出与备份导入。
  PDF export and backup import.

---

## 技术栈 / Tech Stack

- Kotlin 1.9.24 / Jetpack Compose (Material 3)
- Room 2.6.1 + KSP
- Coroutines & Flow, Navigation Compose
- Android Gradle Plugin 8.5.2, Gradle 8.7
- minSdk 26, targetSdk 34, JDK 17

## 构建 / Build

前置条件 / Prerequisites：JDK 17、Android SDK 34。Gradle wrapper 已内置，无需单独安装 Gradle。

```bash
# macOS / Linux
./gradlew assembleDebug
./gradlew testDebugUnitTest

# Windows
gradlew.bat assembleDebug
gradlew.bat testDebugUnitTest
```

构建产物 / Output：`app/build/outputs/apk/debug/app-debug.apk`

也可以直接用 Android Studio 打开本目录，等待 Gradle 同步后运行 `app` 配置。
You can also open this folder in Android Studio, let Gradle sync, and run the `app` configuration.

## 安装 / Install

仓库内提供了预编译的 debug APK：`releases/app-debug.apk`。该包使用 debug 签名，仅适合测试安装。
A prebuilt debug APK is available at `releases/app-debug.apk`. It uses a debug signature and is intended for testing only.

```bash
adb install -r releases/app-debug.apk
```

## 项目结构 / Project Structure

```text
app/src/          Kotlin 源码（扁平布局，由 build.gradle.kts 中的 kotlin.srcDir("src") 生效）
app/src/main/     AndroidManifest 与资源文件
app/srcTest/      单元测试（编辑器与坐标逻辑）
releases/         预编译 APK
gradle/           版本目录与 Gradle wrapper
```

`app/src/` uses a flat layout instead of the default `src/main/java` tree. This is enabled by `kotlin.srcDir("src")` in `app/build.gradle.kts`.
