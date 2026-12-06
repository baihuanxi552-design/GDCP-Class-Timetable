# 个人课表 Android 3.2.36

- **升级 Miuix `0.9.5-rc04`（移除旧版 Haze）**：全面接入 `miuix-ui`、`miuix-preference`、`miuix-glass`、`miuix-blur`、`miuix-material`、`miuix-squircle`、`miuix-nav` 与 `miuix-icons-symbol`，同时完整保留原版自定义动效与页面景深模糊体验。
- **全新动态主题系统（`ThemeSettings`）**：支持 6 种配色模式（跟随系统、浅色、深色、莫奈·跟随系统/浅色/深色）、8 种主题色源、2 种色彩规范（2021 / 2025）与 10 种调色盘风格，并修复经典浅/深色模式下 `GlassCard` 分区对比度不足问题。
- **顶栏渐进模糊、底栏与「关于」页打磨**：修复 `GlassTopAppBar(progressiveBlur = true)` 滚动时的马赛克/色块伪影；优化底栏居中排布与窄按钮文字垂直居中；「关于」页应用图标采用超椭圆裁剪；教学周卡片升级为双行布局。
- **首页与桌面小部件集成「一言」（Hitokoto）**：支持分类切换、1 小时缓存、手动点击换句与桌面小部件同步展示，内置 `null` 字段过滤与作者/出处去重清洗。
- **教务自动同步与备份精简**：以加密的 `JwAutoSync` 为核心，在「关于」页提供一键同步，补全 `BackupData` 对 `jwPersonal` 与 `jwActive` 字段的导出与恢复支持，精简首次引导流程。
- **动效规范还原与发布优化**：还原课表/关于切换（`420ms`）、顶栏文字模糊聚焦过渡、设置页 `depthSurface` 景深（`500ms`）及 `+` 按钮真实位置展开收起（`440ms`/`480ms`）；启用 Release R8 混淆压缩与 ART Baseline/Startup Profiles（`minSdk = 33`、`targetSdk = 35`、`versionCode = 83`）。

与历史正式版（3.2.0—3.2.5 等）使用相同签名证书，可直接覆盖安装。不含任何预置个人课表、账号或密码数据。

本地 Release 构建、R8 压缩、16 项单元测试、对齐、v3 签名验签与空课表校验已全部通过；尚未在真机实测安装运行。
