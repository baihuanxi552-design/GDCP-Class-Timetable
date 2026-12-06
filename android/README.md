# Android 3.2.24

无内置课表，支持完整课表 JSON 备份导入/导出及自建课程。包名 cn.gdcp.timetable，versionCode 71。

以本地 3.2.19 源码为基线。在「关于」中可直接进入「同步教务系统」，解析、核对并保存个人课表。WebView 在本机保留登录状态，学校会话过期后需重新登录。

构建：JDK17+、SDK35，运行 `./gradlew assembleRelease testDebugUnitTest lintRelease`。发布 APK 需使用自己的签名密钥。

Miuix、Compose 与 Haze 的第三方许可随工程保留。
