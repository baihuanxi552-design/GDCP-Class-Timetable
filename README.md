# 广交个人课表

[![License: AGPL v3](https://img.shields.io/badge/License-AGPL_v3-blue.svg)](LICENSE)
[![Android build](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/actions/workflows/build-empty.yml/badge.svg)](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/actions/workflows/build-empty.yml)
[![Latest release](https://img.shields.io/github/v/release/baihuanxi552-design/GDCP-Class-Timetable)](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/latest)

面向广东交通职业技术学院的本地课表工具，包含静态网页版、Android 和 iOS 客户端。发行包不内置个人课表、教务账号、密码或教师名单。Android 正式包包含电费查询的共用标识。项目并非学校官方应用，课表结果应以教务系统为准。

- 在线使用：<https://baihuanxi552-design.github.io/GDCP-Class-Timetable/>
- [iPhone 1.0.0 · IPA 和校验文件](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/tag/ios-v1.0.0) · [云编译、自签与续签教程](#ios)
- [Android 3.8.4 · APK 和对应源码](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/tag/android-v3.8.4) · [应用预览](https://baihuanxi552-design.github.io/GDCP-Class-Timetable/app/)
- 网页版 3.3.2。仓库的 `android/` 目录保留 3.2.37 源码。构建 Android 3.8.4 请使用对应 Release 内的 `Personal-Timetable-3.8.4-source.zip`。

### 广交 Android 3.8.4

- 首次设置或在“设置 → 教务账号与自动同步”绑定教务系统学生端账号。已绑定教务账号或确认过网页导入的用户可沿用原设置。旧版用统一登录同步课表的用户需改绑教务账号，本地课表和自建课程会保留。
- 考试、成绩、教务学分、培养方案、教务周历和选课信息首次无记录时自动查询。再次进入或切换至有记录的学期，可选“立即同步”或“暂不同步”。失败时保留上次结果。学校明确返回关站信息时会显示“教务系统已关闭”。
- 学校统一登录仅用于融合门户服务，可查询待办、借阅、请假、实习、第二课堂汇总等。另有四校区地图、广交校历和清远宿舍电费查询。部分学校服务使用明文 HTTP，详见[隐私说明](PRIVACY.md)。

<a id="ios"></a>

## iOS 版上手指南

**广交个人课表 1.0.0** 面向 iOS 16 及以上的 iPhone。可切换日课表、周课表和第 1–20 周，查看课程详情，按课名区分颜色，添加、编辑、删除自建课，并从教务网页或 JSON 导入个人课表。支持 2026–2027 学年第一学期的清远、天河、花都、国际校区。首版没有桌面小部件，也不会在后台登录教务系统。

[下载未签名 IPA](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/download/ios-v1.0.0/Personal-Timetable-iOS-1.0.0-unsigned.ipa) · [下载校验文件](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/download/ios-v1.0.0/SHA256SUMS.txt) · [直接看安装步骤](#install-ipa) · [续签及数据保留](#renew-ipa)

| 现有设备 | 可以完成什么 |
| --- | --- |
| Windows 浏览器和 GitHub 账号 | 编译 iOS、在云端 iPhone 模拟器运行测试、下载模拟器截图和 IPA |
| 再加自己的 iPhone、数据线和 Apple 账户 | 在 Windows 上给 IPA 签名，在手机上安装、续签并验证学校登录 |

### 从 GitHub 编译

1. 打开[课表仓库](https://github.com/baihuanxi552-design/GDCP-Class-Timetable)。想查看结果，可以直接进 [iOS 构建记录](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/actions/workflows/ios.yml)。想亲自编译，先点右上角 **Fork**，在自己账号下创建副本。
2. 保留根目录下的 `android/gradlew` 和 `android/gradle/wrapper/`，构建脚本会复用它们。在自己的副本中打开 **Actions**。若默认关闭，先阅读工作流并启用。选择 **iOS build and test → Run workflow → main → Run workflow**。入口见 [GitHub 手动运行说明](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)。无需在 GitHub 中设置 Apple 账号、证书或学校账号。
3. 打开刚创建的运行记录。绿色对勾说明构建和自动化测试都通过。红色叉号时，展开失败步骤，先看第一条 `error:` 或 Gradle 的 `What went wrong`，按报错调整后重跑。
4. 登录 GitHub 后，在运行记录底部的 **Artifacts** 下载 `simulator-proof` 看测试摘要、截屏和附件清单。下载 `unsigned-iphone` 得到产物 ZIP。**只解压外层 ZIP**，保留里面的 IPA 和校验文件。构建记录中的临时产物会过期，正式发布的文件在 [Releases](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/tag/ios-v1.0.0)。
5. 在解压目录打开 PowerShell 运行下面的命令。将结果和 `SHA256SUMS.txt` 对照，同一批文件的值应完全相同。自己重新编译时应使用那一轮生成的校验文件。

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\Personal-Timetable-iOS-1.0.0-unsigned.ipa
```

### 理解这条构建流程

- [工作流](.github/workflows/ios.yml) 在 GitHub 托管的 macOS 机器上运行。它有读取仓库的权限，编译成功后上传产物供下载，公开 Release 由维护者单独发布。
- [prepare-miuix.sh](ios/prepare-miuix.sh) 调用仓库内的 Gradle Wrapper。Kotlin Multiplatform 将 [Miuix 控件](ios/Miuix/src/iosMain/kotlin/TimetableTabs.kt) 分别编译为真机和模拟器的静态框架。SwiftUI 通过 `UIViewControllerRepresentable` 挂载 Compose 控制器，在两边同步选中项。可对照 [Miuix 入门](https://compose-miuix-ui.github.io/miuix/guide/getting-started) 和 [Kotlin 与 SwiftUI 的互操作示例](https://kotlinlang.org/docs/multiplatform/compose-swiftui-integration.html)。
- [TimetableApp.swift](ios/Sources/TimetableApp.swift) 管理本地保存，[Schedule.swift](ios/Sources/Schedule.swift) 计算课程和时间，[TimetableView.swift](ios/Sources/TimetableView.swift) 负责展示。初学时可以在自己的副本改一句欢迎文案并提交到 main，再对照新生成的模拟器截图。
- Xcode 分两路运行。真机分支用 `generic/platform=iOS` 和 `CODE_SIGNING_ALLOWED=NO` 生成 arm64 的 `Timetable.app`，按 `Payload/Timetable.app` 的目录层级压缩为 IPA。模拟器分支用独立的 iOS Simulator SDK 运行 [数据测试](ios/Tests/TimetableTests.swift) 和 [界面测试](ios/UITests/TimetableUITests.swift)。即使两边都是 arm64，模拟器应用也不能复制到真机运行。
- 如果以后有 Mac，安装 Xcode、JDK 21 和 iPhone 模拟器后，可在仓库根目录执行 `bash ios/prepare-miuix.sh`，再用 Xcode 打开 [Timetable.xcodeproj](ios/Timetable.xcodeproj)，选择 Timetable 和 iPhone 模拟器，按 ⌘U 测试或 ⌘R 运行。

<a id="install-ipa"></a>

### 用 Windows 自签与安装

这里的“自签”指用自己的 Apple 开发身份给自己的设备配置开发签名。公开的 IPA 没有绑定任何人的证书，直接用 Safari 下载无法完成安装。每位使用者在自己的设备上操作。没有 iPhone 时做到上一节即可。

1. 从 [对应的 Release](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/tag/ios-v1.0.0) 下载 `Personal-Timetable-iOS-1.0.0-unsigned.ipa` 和校验文件，按上面的方法核对。
2. Windows 安装 [Apple iTunes](https://www.apple.com/itunes/) 提供的设备驱动。从 [iloader 开源仓库](https://github.com/nab138/iloader) 进入[官方 Releases](https://github.com/nab138/iloader/releases/latest)，普通 x64 电脑可选 `iloader-windows-x64.msi`。它是第三方工具，请自行审阅来源及登录说明。
3. 用支持数据传输的 USB 线连接 iPhone，解锁手机，按提示信任自己的电脑。确认电脑可以识别设备，打开 iloader，选择该设备，按提示用自己的 Apple 账户登录并完成验证。
4. 在 iloader 选择 **Import IPA**，选中课表的 IPA，按提示完成签名与安装。安装本应用不需要再装 SideStore 或导入别人的设备配对文件。不要把 Apple 密码、验证码、证书、设备配对文件交给维护者或在线代签网站。
5. 若提示未信任开发者，在 iPhone 的 **设置 → 通用 → VPN 与设备管理** 中，只信任自己账户对应的开发者，按系统要求确认或重新启动。可参考 [SideStore 的中文设备信任说明](https://docs.sidestore.io/zh/docs/installation/install)。
6. 按系统提示到 **设置 → 隐私与安全性 → 开发者模式**，阅读安全提示后开启、重启并再次确认。若尚未出现该项，先完成设备配对和安装。详见 [Apple 开发者模式说明](https://developer.apple.com/documentation/xcode/enabling-developer-mode-on-a-device)。
7. 打开“个人课表”，选择校区。建议先添加一门自建课，关闭再打开应用，确认课程已保存，再登录学校网页，选本学期全部周次，点“读取课表”核对预览，确认后导入。学校账号只在学校网页输入。

<a id="renew-ipa"></a>

### 续签与问题排查

| 看到的情况 | 先做什么 |
| --- | --- |
| Windows 能充电却看不到手机 | 解锁后重新插入数据线，检查 iTunes 能否识别手机，确认“信任这台电脑” |
| 签名成功但图标点不开 | 对照上面的两个设置，检查自己的开发者身份是否受信任、开发者模式是否已经重启确认 |
| 使用几天后提示应用不可用 | 连接电脑，用原账户重新签名并覆盖安装，保留原应用 |
| 提示无法覆盖或出现两个图标 | 确认签名团队与应用标识。请先在原应用里导出备份，避免删除后丢失本地课程 |

- 按 [Apple 免费个人团队的限制](https://developer.apple.com/help/account/basics/about-your-developer-account/)，开发描述文件有效期通常为 7 天，每台设备最多安装 3 个这类应用。建议第 6 天在课表设置里导出 JSON，保存到应用目录之外。将设备重新接到电脑，在 iloader 中用同一 Apple 账户、同一个应用标识再执行 **Import IPA**，选原包或新版包覆盖安装。打开后核对校区、自建课和周次。换签名团队或标识可能无法覆盖，先备份，避免先删应用导致数据丢失。
- 若需要恢复，打开课表的 **设置 → 从文件导入或恢复**，选择已导出的备份，检查预览后点“确认恢复”。完整备份会替换本地校区、教务课程和自建课。单独导入广交个人课表 JSON 只更新教务课程，保留自建课。请勿使用班级目录或其他学校的备份。
- 若提示证书数量受限，先核对同一账户的其他开发应用，不要盲目撤销证书。
- 模拟器测试使用虚构课表和离线模拟教务页面。设备信任、真实账号登录、证书有效期和真机触控仍需在 iPhone 上验证。请勿把真实课表、日志中的账号、Cookie 或验证码提交到公开 Issue。

## 网页版与 Android 版功能

- 日课表、周课表、课程详情和桌面小部件
- 小部件独立选择今天、明天或固定日期，长教室分行／轮播，按实际尺寸排列彩色课程卡片
- 完整欢迎引导、按钮展开、设置完成页及重新引导
- 本机自建课程以及 JSON 备份导入、导出
- 通过学校官方教务页面导入个人课表
- 深色模式、系统字体缩放和减少动态效果支持
- 网页数据保存在浏览器本地；Android 数据保存在应用私有存储

解析失败、学期不匹配或登录失效时保留已有课表。Android 3.8.4 可在“关于”中手动同步。隐藏启动提醒后，已开启的自动检查间隔至少 6 小时。[仓库内的同步说明](android/JW-REFRESH.md)仅对应旧版。

## 隐私与数据

本项目不运营课表后端，也不收集账号密码。iOS 在应用内的学校网页登录，关闭页面后不持久化会话。网页版导入结果和应用课表保存在本机。具体的数据范围、网络请求和删除方式见 [PRIVACY.md](PRIVACY.md)。

提交 Issue、测试文件或 Pull Request 前，请移除姓名、学号、教师、教室、Cookie、ticket、课表和签名密钥等信息。测试数据应使用虚构内容。

## 本地运行

网页版是静态文件，无构建步骤：

```bash
python -m http.server 8000
```

然后访问 <http://localhost:8000>。

构建 Android 3.8.4 请下载 [Personal-Timetable-3.8.4-source.zip](https://github.com/baihuanxi552-design/GDCP-Class-Timetable/releases/download/android-v3.8.4/Personal-Timetable-3.8.4-source.zip)，在解压后的 `android-compose/` 目录按 README 操作。未配置电费标识时可构建 Debug 版。源码附件不含实际标识、个人数据和签名材料。

以下命令仅用于仓库内的 Android 3.2.37，需要 JDK 21 和 Android SDK 37.2。

```bash
cd android
./gradlew assembleRelease testDebugUnitTest
```

构建得到的是未签名 Release APK。正式发布必须使用维护者自己的签名密钥；密钥及密码不得提交到仓库。CI 还会检查 APK 中的 `school-data.json` 不含预置课表。

## 参与项目

提交代码前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md) 和 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。安全问题按 [SECURITY.md](SECURITY.md) 报告。

## 许可证

除另有明确标注的第三方内容外，本项目原创代码和文档采用 [GNU Affero General Public License v3.0 only](LICENSE)（SPDX：`AGPL-3.0-only`）。运行在网络上的修改版本也必须向用户提供对应源代码。

第三方组件、衍生文件和完整归属见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。其中 Apache-2.0、MIT 等组件仍按各自许可证提供，不因本项目许可证而改变。

Copyright © 2026 baihuanxi552-design and contributors.
