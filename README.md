<p align="center">
  <img src="iosApp/paralino-ios/Assets.xcassets/AppIconDev.appiconset/paralinoDEV-icon-1024-full.jpg" alt="icon" width="96" height="96" />
</p>

<h1 align="center">Paralino Lite</h1>

<p align="center">
  自建服务器版 · 端到端加密的实时位置共享 App（Android / iOS）
</p>

---

本仓库是基于 [Paralino](https://github.com/paralino/paralino)（AGPL-3.0）的个人定制版：
客户端保留 Kotlin Multiplatform + Compose Multiplatform 工程，后端使用自建的轻量服务
**paralino-lite**（Appwrite 兼容的 HTTP + WebSocket API），**所有付费功能已解锁**。

| 平台 | 应用名 | 包名 / Bundle ID | 构建产物 |
|---|---|---|---|
| Android | **存存在哪里** | `app.paralino.android.dev`（directDebug） | 侧载 APK |
| iOS | **小矮在哪里** | `app.paralino.ios.test` | 未签名 IPA |

- 服务端地址：`http://123.57.223.181:8081`
- 账号体系：邮箱 + 密码（客户端本地派生 loginKey：Argon2id + HKDF）
- 分支：只维护 `lite`（默认分支）

## 功能

- 群组 / 个人空间实时位置共享，多设备，端到端加密（parasodium）
- 位置历史（按天存储、可分享给群成员），历史记录按设备聚合
- 隐私区、地点（geofence）提醒、低电量提醒
- 定位设置：平衡档、高精度、位置过滤、省电档；iOS 端另有后台指示器 / 自动暂停开关
- 推送：WebSocket 长连接 + 本地通知；「正在查看你的位置」同时发 Bark 推送
- 自定义中文应用名、图标和情侣头像

> 兼容性说明：原版 Paralino 使用官方 Appwrite 后端与 Google Play / App Store 内购；本版本改为自建后端并解锁全部功能，与上游项目没有隶属关系。

## 目录结构

- `androidApp`：Android 应用壳（`direct` 等 flavor、调试/发布构建）
- `iosApp`：Xcode 工程（SwiftUI / Compose 混排），含通知扩展与 Widget 扩展
- `shared`：把 KMP 内核接到两端的公共库
- `core-*`：共享业务与 UI（domain / presentation / ui / resources / db 等）
- `parasodium`、`appwrite-android`、`iosApp/appwrite-apple`：子模块

## 本地构建（Android）

需要 JDK 21 与 Android SDK（platform 37 / build-tools 37）。

```bash
./gradlew :androidApp:assembleDirectDebug
# 产物：androidApp/build/outputs/apk/direct/debug/*.apk
```

要连自建服务端，在仓库根目录放 `user.properties`：

```properties
devServerUrl=http://123.57.223.181:8081
devServerKey=paralino-lite
devPublicServerUrl=http://123.57.223.181:8081
```

## iOS

用 Xcode 打开 `iosApp/paralino-ios.xcodeproj` 即可本地调试（真机安装需要自己的签名 Team）。
CI 出的是**未签名 IPA**，用 GitHub Actions 的 `iOS build (zh-CN, unsigned)` 工作流构建，
拿到后用签名工具（如轻松签 / 全能签）侧载到自己的设备。

## 出包（GitHub Actions）

在仓库 **Actions** 页面选择 workflow → **Run workflow**（分支选 `lite`）：

| Workflow | Artifact | 说明 |
|---|---|---|
| `iOS build (zh-CN, unsigned)` | `paralino-zh-unsigned-ipa` | 未签名 IPA（macOS 26 runner，约 30 分钟） |
| `Android build (paralino-lite)` | `paralino-lite-debug-apk` | 需要输入 `server_url`，产出连指定服务端的 debug APK |
| `Android build (zh-CN)` | `android-zh-apk` | Android 中文构建 |
| `Tests` | – | 单元测试 |

跑完后在 run 页面底部 **Artifacts** 下载。仓库没有配置 Secrets，全部 workflow 都不需要额外 token。

## 服务端

`paralino-lite`（Python + SQLite，Appwrite 兼容子集，含 HTTP 与 WebSocket）是独立项目，
不在本仓库内；客户端通过 `user.properties` / Info.plist 里的服务地址指向它即可。
自助部署时，只要协议兼容，把上面所有出现 `123.57.223.181:8081` 的位置换成你的地址即可。

另外，客户端内置了字体/图标/头像等资源，全部 Free 功能由服务端 `/config` 下发的 plan 决定（本仓库对应后端已全开）。

## License

[AGPL-3.0](LICENSE)
