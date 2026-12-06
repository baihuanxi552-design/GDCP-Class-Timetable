# 广交个人课表（`cn.gdcp.timetable`）交接文档：`3.2.27` → `3.2.36`

> **范围说明**：本文档仅记录以 **`3.2.27`（`Personal-Timetable-3.2.27-source.zip`）** 为基线、演进至当前 **`3.2.36 (versionCode = 83)`** 的全部改动、架构约束、设计规范与避坑经验，供下一位 AI 接手继续迭代。

---

## 1. 核心原则（接手前必读）

用户在多轮迭代中明确了以下不可违背的设计底线：

1. **Miuix 对齐边界**：仅在 Miuix `0.9.5-rc04` 已有对应实现时替换为 Miuix 组件（如 `GlassTopAppBar`、`GlassNavigationBar`、`GlassCard`、`GlassDropdownPreference`、`GlassBottomSheet`、`ThemeController`）；**Miuix 尚未提供等价实现的前端效果与自定义动效必须完整保留**，包括：
   - 添加课程按钮的自定义展开/收起过渡（`ButtonPageExpansion.kt`）。
   - 课表 ↔ 关于页面切换时，顶栏标题（`个人课表` / 校区 / `关于`）在原地「清晰 → 模糊淡出 → 新页滑入后由模糊到清晰」的 `RenderEffect` 过渡。
   - 偏优雅克制的原版动效速率（`420ms` / `500ms FastOutSlowInEasing`）与背景 `depthSurface` 景深模糊缩放。
   - 首次引导页自定义流光着色器（`FirstWelcome.kt`）。
   - 高可读性纯色微染课程卡片（`CourseCard` 与 `WeeklyGrid` 课程块保持实色低饱和 tinted 卡片，不做成看不清文字的纯透明玻璃）。
2. **数据与同步重心**：以 `JwAutoSync`（硬件密钥 AES-GCM 加密的教务自动同步）为核心，在「关于」页保留一键「同步教务系统」，移除旧版班级静态课表切换逻辑（`更改课表` / `SetupChoices` / `切回个人课表` / 硬编码 3–4 周军训与体育提示 / 首页常驻小部件引导卡片）。
3. **版本演进**：当前版本为 **`3.2.36`（`versionCode = 83`）**，后续发版递增 `versionCode` 与 `versionName`，并同步更新 `app/build.gradle.kts` 与 `MainActivity.kt` 中「关于」页的版本号文案。

---

## 2. 构建工具链与依赖栈

| 项目 | `3.2.27` 基线 | `3.2.36` 当前状态 |
| :--- | :--- | :--- |
| Gradle Wrapper | 旧版 | `9.9.3`（`gradle/wrapper/gradle-wrapper.properties`） |
| AGP | 旧版 | `9.5.3` |
| Kotlin / Compose / Serialization 插件 | 旧版 | Kotlin `2.5.0`、Compose Multiplatform `1.13.0` |
| SDK / JVM | 旧版 | `compileSdk = 37.2`、`buildToolsVersion = 37.0.0`、`minSdk = 33`、`targetSdk = 35`、JVM `21` |
| UI 组件库 | 旧版 Miuix + `haze-android-1.5.4.aar` | **Miuix `0.9.5-rc04`** 全套 OS4 Glass 模块（移除 `haze`） |
| 发布优化 | 基础配置 | R8 混淆与资源压缩（`isMinifyEnabled = true`、`isShrinkResources = true`、`app/proguard-rules.pro`）+ ART Baseline/Startup Profiles（`androidx.profileinstaller:1.4.1`） |

当前 `app/build.gradle.kts` 引入的 Miuix 模块：
- `miuix-ui`、`miuix-preference`、`miuix-glass`、`miuix-blur`、`miuix-material`、`miuix-squircle`、`miuix-nav`、`miuix-icons-symbol`（统一版本 `0.9.5-rc04`）。

---

## 3. 相对 `3.2.27` 的完整文件变更清单

### 3.1 新增文件（5 个）
- `app/src/main/java/cn/gdcp/timetable/ThemeSettings.kt`：Miuix `0.9.5-rc04` 动态主题与经典浅/深色卡片对比度适配。
- `app/src/main/java/cn/gdcp/timetable/HitokotoClient.java`：「一言」（Hitokoto）接口请求、缓存、去重、设置项与桌面小部件文案格式化。
- `app/proguard-rules.pro`：R8 保留规则。
- `app/src/main/baseline-prof.txt`、`app/src/main/startup-prof.txt`：ART 基准配置文件与启动配置文件。

### 3.2 移除文件（4 个）
- `app/libs/haze-android-1.5.4.aar`
- `app/libs/HAZE-LICENSE.txt`
- `app/libs/README.md`
- `app/src/main/assets/HAZE-LICENSE.txt`

（已完全迁移至 Miuix 原生 `miuix-blur` 的 `rememberLayerBackdrop` + `layerBackdrop` + `GlassTopAppBar(progressiveBlur = true)`。）

### 3.3 修改文件（13 个）
- 构建配置：`build.gradle.kts`、`app/build.gradle.kts`、`gradle.properties`、`gradle/wrapper/gradle-wrapper.properties`
- 主界面与引导：`MainActivity.kt`、`FirstWelcome.kt`、`SetupComplete.kt`
- 教务同步与导入：`JwAutoSyncCard.kt`、`JwImportUi.kt`、`BackupData.java`
- 桌面小部件：`BaseWidgetProvider.java`、`WidgetRefreshReceiver.java`、`app/src/main/res/layout/widget_large.xml`

---

## 4. 功能与 UI 改动明细

### 4.1 主题系统与浅/深色分区对比度（`ThemeSettings.kt` + `MainActivity.kt` + `JwImportUi.kt`）
- 引入 `AppThemeState` 与 `ThemeSettings`（持久化至 `SharedPreferences("school")`，键名：`themeColorMode`、`themeKeyColorIndex`、`themeColorSpec`、`themePaletteStyle`）：
  - **6 种配色模式（`ColorSchemeMode`）**：跟随系统、浅色模式、深色模式、莫奈·跟随系统、莫奈·浅色、莫奈·深色（默认 `MonetSystem`）。
  - **8 种主题色源（`keyColor`）**：跟随系统壁纸、澎湃蓝、翡翠绿、丁香紫、落日橙、樱花粉、青碧色、曜石红。
  - **2 种色彩规范（`ThemeColorSpec`）**：2021 规范、2025 规范（默认 `Spec2025`）。
  - **10 种调色盘风格（`ThemePaletteStyle`）**：TonalSpot、Neutral、Vibrant、Expressive、Rainbow、FruitSalad、Monochrome、Fidelity、Content、CMF。
- 通过 `ThemeController` 实现应用内实时切换，并同步更新 `MainActivity`、`JwImportActivity` 以及状态栏/导航栏图标反色（`isAppearanceLightStatusBars` / `isAppearanceLightNavigationBars`）。
- **经典浅/深色分区修复（`appGlassCardColors()`）**：Miuix 原生 `GlassCardDefaults.colors()` 在非莫奈浅色模式下为极浅半透明，铺在白色背景上几乎无分区。`appGlassCardColors()` 在非莫奈浅色模式返回 `#F2F3F6` 实体浅灰卡片、在非莫奈深色模式返回 `onSurfaceContainer.copy(alpha = 0.11f)`，在莫奈动态取色模式下回退原生 `GlassCardDefaults.colors()`。

### 4.2 顶栏渐进模糊、底栏与「关于」页图标（`MainActivity.kt`）
- **顶栏渐进模糊修复**：所有使用 `GlassTopAppBar(progressiveBlur = true, backdrop = backdrop)` 的页面（主界面、设置页、添加课程页）统一使用 `rememberLayerBackdrop(backgroundColor = colors.background)`，并在滚动内容容器上叠加不透明 `.background(colors.background)`，彻底消除顶部滚动时的马赛克/色块伪影。
- **底部导航栏**：`GlassNavigationBar` 居中排布并限制最大宽度 `widthIn(max = 264.dp)`，右侧挂载 `GlassFloatingActionButton`（白色 `+` 图标 `tint = colors.onPrimary`）。
- **「关于」页应用图标**：采用小米 2021 Logo 精确超椭圆数学公式 $|x|^3 + |y|^3 = 1$（$n = 3$，`XiaomiLogoShape`）进行裁剪。
- **全局文字居中适配（`centeredTextStyle`）**：针对自定义字体垂直偏移问题，定义 `centeredTextStyle`（`TextAlign.Center` + `PlatformTextStyle(includeFontPadding = false)` + `LineHeightStyle(Alignment.Center, Trim.Both)`），并在星期按钮、周次按钮、节次加减按钮等窄按钮上统一设置 `minWidth = 0.dp`、精简 `insideMargin` 与 `maxLines = 1, softWrap = false`。
- **教学周卡片双行布局**：第一行放置 `第 XX 周` + `< 选周 >`；第二行放置日期范围、课程节数与 `回到本周` 按钮，避免小屏裁切。

### 4.3 设置页组件对齐最新 Miuix（`MainActivity.kt`）
- 设置页中所有下拉选择项（「所在校区」「首页与小部件一言」「配色模式」「主题色源」「色彩规范」「调色盘风格」）均升级为最新 Miuix **`GlassDropdownPreference(backdrop = backdrop)`**（弹窗挂载在 `Scaffold` 根层 `MiuixPopupUtils`，不会与 `layerBackdrop` 产生递归）。

### 4.4 「一言」（Hitokoto）集成与桌面小部件（`HitokotoClient.java`、`MainActivity.kt`、`BaseWidgetProvider.java`、`WidgetRefreshReceiver.java`、`widget_large.xml`）
- **接口**：`https://v1.hitokoto.cn/?encode=json`（按分类附加 `&c=d|i|k|a`），缓存有效期 1 小时，手动刷新防抖 `1500ms`，离线或超时静默保留上次缓存。
- **设置项**：在设置页提供「首页与小部件一言」下拉（`开启 · 全部 / 文学 / 诗词 / 哲学 / 动画 / 关闭`，键名 `hitokotoOption`）。
- **首页呈现**：取消「今天」卡片中与下方重复的今日课程概览，直接展示日期 +「一言」正句与出处，点击卡片可手动换一句。
- **桌面小部件**：在 `widget_large.xml` 中增加 `widget_hitokoto` 文本位，由 `BaseWidgetProvider` 同步渲染，并随 `WidgetRefreshReceiver` 定时/切换更新。
- **已知坑位与已做修复**：
  - Android `org.json.JSONObject.optString` 在字段为 JSON `null` 时会返回字面量 `"null"`；已用 `isNull(key)` + `"null"` 过滤修复。
  - 当接口返回的 `from_who` 与 `from` 相同或互为包含（例如 `Sodium_Sulfate《Sodium_Sulfate》`）时，通过 `formatAttribution()` 自动去重；同时 `source(Context)` 在读取旧缓存时也会实时清洗历史重复记录。

### 4.5 备份与教务同步清理（`BackupData.java`、`JwAutoSyncCard.kt`、`JwImportUi.kt`）
- 修复 `BackupData.java` 对 `jwPersonal` 与 `jwActive` 字段的导出、校验与恢复支持。
- 简化首次引导页（`OnboardingSetupPage`）：仅保留校区选择 + 教务账号绑定（可稍后绑定），移除旧版静态班级选择。

### 4.6 全应用动效规范与速率还原（`MainActivity.kt`、`ButtonPageExpansion.kt`）
已全量排查并恢复为与 `3.2.27` 一致的动效语言：

| 交互场景 | 实现方式 | 速率与缓动 | 视觉细节 |
| :--- | :--- | :--- | :--- |
| **课表 ↔ 关于 切换** | `mainTransition.AnimatedContent` + `pageSwipe`（阈值 `56.dp`，不抢占横向周课表手势） | `420ms FastOutSlowInEasing` | 整页水平滑入/滑出 |
| **主页面顶栏文字过渡** | `mainTransition.AnimatedContent` + `TextBlurCache(8.dp)` | 退场 `260ms`；进场延迟 `120ms` + `360ms FastOutSlowInEasing` | 旧标题原地 `0 → 8.dp` 模糊 + `0.95×` 缩放淡出；新页面到位后由 `8.dp` 模糊聚焦至清晰 |
| **打开 / 关闭 设置页** | `settingsTransition.AnimatedContent` + `guideLayeredTransition` + `depthSurface` | `500ms FastOutSlowInEasing`；底栏退场 `480ms` / 回弹 `300ms + 220ms delay` | 背景主页面 `0.94×` 缩放 + 设备屏幕圆角 + `14.dp` 景深模糊 + `0.20` 压暗遮罩；返回前等待软键盘收起 |
| **日 / 周课表与日期切换** | `scheduleTransition.AnimatedContent` + `scheduleLayeredTransition` + `depthSurface` | `500ms FastOutSlowInEasing`（高度增大时延迟 `180ms`） | 内容层景深过渡与平滑高度变换 |
| **点击 `+` 添加课程** | `ButtonPageExpansion.kt` | 展开 `440ms` / 收起 `480ms FastOutSlowInEasing` | 从 `+` 按钮真实位置展开与精准收回 |

---

## 5. 重要避坑备忘（给下一位 AI）

1. **`addBounds` 坐标保护**：在 `MainActivity.kt` 中，更新 `+` 按钮屏幕坐标 `addBounds` 必须保留条件 `if (!customMounted && !settingsMounted && backgroundDepth < 0.01f)`。否则打开页面时父容器的 `depthSurface`（`0.94×` 缩放）会污染 `addBounds`，导致关闭添加课程页时动画无法精准收回到 `+` 按钮上。
2. **`GlassTopAppBar` 渐进模糊**：任何新增或重构的带 `progressiveBlur = true` 的页面，必须同时给 `rememberLayerBackdrop(backgroundColor = colors.background)` 传背景色，并给滚动容器加 `.background(colors.background)`。
3. **`Transition.AnimatedContent` 签名**：扩展函数 `transition.AnimatedContent(...)` **没有** `label` 参数（只有独立 `AnimatedContent(...)` 有），不要误传 `label` 导致 Kotlin 编译报错。
4. **不要随意替换为 `HorizontalPager` 或 `NavDisplay(NavTransitions.MiuixDefault)`**：这两者的默认速率过快且缺少 `depthSurface` 与顶栏文字模糊过渡，会破坏用户明确的动效要求。
5. **构建与签名注意**：本交接源码包已剥离所有本地签名密钥、密码、`local.properties` 及临时构建缓存；在目标环境构建 Release 包时，直接运行 `./gradlew assembleRelease`，再使用用户自己的 keystore 对齐（`zipalign -f -p 4`）并进行 APK Signature Scheme v3 签名即可。
