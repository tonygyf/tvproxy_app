<p align="center"><img src="app/src/main/ic_launcher-playstore.png" alt="TV Proxy" width="112" /></p>

<h1 align="center">TV Proxy</h1>

<p align="center">面向 Android TV 的遥控器优先代理控制台</p>

<p align="center"><strong>简体中文</strong> · <a href="README.en.md">English</a></p>

<p align="center">
  <a href="docs/COMPATIBILITY.md"><img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84" alt="Android 7.0+" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPLv3-blue" alt="GPLv3" /></a>
  <a href="https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0"><img src="https://img.shields.io/badge/preview-v1.1.0-526D82" alt="Preview v1.1.0" /></a>
</p>

TV Proxy 为小米 Android TV 等需要直接管理系统 HTTP 代理的设备提供订阅导入、节点切换、连接控制和网络诊断。应用在电视本机启动回环 HTTP 代理，通过一次性 ADB 授权写入系统全局代理，提供可用遥控器完成的操作流程。

项目针对维护者的小米电视开发场景：目标设备没有可用的 `VpnService` 路径。此约束不代表所有小米或 Android TV 设备都缺少该服务。实际流量覆盖范围取决于各 App 是否遵循系统 HTTP 代理。

**项目状态（2026-12-26）**　[v1.1.0 预发布](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0) 已上线，版本号 1.1.0 / versionCode 3，包含新界面、三套主题、连接前节点实测与网络摘要。模拟器 8/8 回归通过；小米电视真机仍待验收。
<!-- tvproxy-source-version: 1.1.0 / 3 -->
<!-- tvproxy-release: v1.1.0 -->

## 导航

| 使用项目 | 了解维护进展 |
| --- | --- |
| [下载与首次使用](#下载与首次使用) | [更新记录](CHANGELOG.md) |
| [功能与交互](#功能与交互) | [Release 记录与发布规范](docs/RELEASES.md) |
| [构建与测试](#构建与测试) | [问题处理台账](docs/ISSUES.md) |
| [兼容性与限制](docs/COMPATIBILITY.md) | [审阅证据索引](docs/REVIEW_EVIDENCE.md) |
| [贡献与反馈](CONTRIBUTING.md) | [许可证与第三方归属](THIRD_PARTY_NOTICES.md) |

## 为什么做这个项目

电视端代理操作同时涉及固件限制和遥控器交互：输入订阅不方便、焦点容易跳离当前区域，关闭代理后桌面及其他 App 还可能保留旧状态。TV Proxy 把这些问题放在同一条操作链路中处理：

- **电视端直接操作：** 首页固定显示连接状态、当前或预选节点，订阅节点列表用遥控器浏览。网络详情单独打开，返回后保留首页焦点。
- **关注系统实际状态：** 断开时写入 `http_proxy=:0`，等待系统有效代理变化，再关闭本地监听和已有隧道；不杀其他 App。
- **更新保留可用配置：** 新订阅先下载并验证，通过后替换正式配置；失败不覆盖原配置。
- **区分检测结果：** 国内直连、代理出口、Cloudflare Trace 和逐站点探测分别展示；图片下载不作为订阅成功的前提。

以上为 v1.1.0 预发布功能。发行及验证范围见 [Release 记录](docs/RELEASES.md)。

![v1.1.0 电视代理首页：暖色主题](docs/evidence/latest-tv-dashboard.png)

*Android 1080p 模拟器实际截图，使用 12 个模拟节点；当前节点与遥控器焦点独立显示。并非真机网络实测。*

[浅色主题](docs/evidence/latest-tv-light.png) · [柔紫主题](docs/evidence/latest-tv-violet.png)

## 功能与交互

| 功能 | 当前实现 |
| --- | --- |
| 订阅导入 | HTTP / HTTPS 的内核兼容 Clash/Mihomo 配置；下载、资源拉取和验证进度 |
| 系统代理 | 本机 `127.0.0.1:7890` HTTP 代理；连接与断开命令顺序执行 |
| 节点选择 | 显示真实节点最多的可选代理组，支持连接前预选和连接后切换，保存上次选择 |
| 节点实测 | 手动批量测 HTTPS 延迟并排序；单独测当前或预选节点的下载速度 |
| 外观 | 暖色、Apple 浅色、Material 3 柔紫三套主题，保存选择 |
| 状态恢复 | 重新进入时处理本应用残留代理；按保存的连接状态进行开机恢复 |
| 网络摘要 | 国内直连 IP、代理出口 IP、Cloudflare 国家/POP、4 个国内和 5 个境外端点 |
| 站点详情 | HTTP 状态、DNS/TCP/TLS/超时结果和请求耗时；详情内独立滚动 |
| 遥控器操作 | 当前节点标识、焦点描边、切换后保留节点焦点、返回先收起详情 |

“批量测延迟”记录各节点到 HTTPS 目标的响应耗时。“测下载速度”通过当前或预选节点最多下载 8 MiB 样本，结果以 Mbps 显示。两项测试可取消，在断开时也能使用，测试期间保留系统代理和当前节点。

“网络详情”显示当前网络路径的 IP、Cloudflare 出口和站点连通性。其他 App 的流量覆盖范围仍取决于它们是否遵循系统代理。

## 下载与首次使用

### 1. 选择安装包

最新公开版：[v1.1.0 预发布](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0)。四种 ABI 均使用 v1.0 原签名，支持覆盖安装；真机验收仍待完成。[校验文件](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/SHA256SUMS.txt)。

| ABI | 适用设备 | v1.1.0 下载 |
| --- | --- | --- |
| `arm64-v8a` | 支持 64 位 ARM 应用的电视/盒子 | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-arm64-v8a-release.apk) |
| `armeabi-v7a` | 使用 32 位 ARM Android 用户空间的电视/盒子 | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-armeabi-v7a-release.apk) |
| `x86` | 32 位 Intel 设备或模拟器 | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-x86-release.apk) |
| `x86_64` | 对应模拟器或设备 | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-x86_64-release.apk) |

用 `adb shell getprop ro.product.cpu.abilist` 查询设备支持的 ABI，不要仅根据芯片是否 64 位选择 APK。

### 2. 完成一次性授权

安装后，在已连接电视的电脑上运行：

```bash
adb shell pm grant com.tvip.proxy android.permission.WRITE_SECURE_SETTINGS
```

这是 ADB 授权，不是普通运行时权限弹窗。固件若禁止该授权，本应用无法设置全局代理。

### 3. 导入并连接

1. 输入或粘贴可信订阅的 HTTP / HTTPS 地址。
2. 选择“导入 / 更新订阅”，等待验证成功。
3. 选择节点，可先测延迟和下载速度，再点击“连接代理”。已连接时可直接切换节点。
4. 打开“网络详情”查看当前网络，按返回键回到首页原来的焦点。
5. 使用“断开代理”恢复系统网络。

更新订阅后，正在运行的配置在**重新连接**后更新。退出页面会保留前台代理服务，它与“断开”是两个操作。手动断开后，下次开机不会因上次使用过代理而自动连回。

## 工作方式

```mermaid
flowchart LR
    Remote[电视遥控器] --> UI[Kotlin / XML 界面]
    UI --> Service[ProxyService 命令队列]
    Service --> Settings[Android 全局代理设置]
    Settings --> System[系统应用代理变更]
    System --> Apps[遵循系统代理的 App]
    Apps --> Local[127.0.0.1:7890]
    Local --> Core[JNI / Mihomo 内核]
    Core --> Network[按订阅规则直连或转发]
```

应用不创建 VPN/TUN 接口，不接管所有设备流量，也不强制其他 App 采用代理。

| 目录 | 职责 |
| --- | --- |
| `app/` | Kotlin / XML 电视界面、服务、启动恢复和诊断 |
| `core/` | Android/JNI/Go 桥接与内置 Mihomo 内核 |
| `common/`、`hideapi/` | 公共上下文、兼容与隐藏 API 支持 |
| `.trae/`、`.agents/` | 开发记录、项目约定和开发技能 |
| `docs/` | 兼容性、发行、问题台账及审阅证据 |

## 构建与测试

已使用的配置：Android Studio、JDK 17、Gradle Wrapper 8.10.2、Android SDK 34、NDK `26.1.10909125`、CMake 3.22+。本轮本机 Go 为 `1.25.5`；模块中的 `go 1.20` 声明不等于已验证的完整工具链下限。当前 Go/NDK 查找逻辑偏向 Windows，其他宿主平台见[兼容性说明](docs/COMPATIBILITY.md)。

```powershell
git clone https://github.com/tonygyf/tvproxy_app.git
cd tvproxy_app
git config core.hooksPath .githooks
.\gradlew.bat :app:assembleAlphaDebug
```

开发时启用 [README 更新检查 Git hook](docs/README_MAINTENANCE.md)：界面、版本变更提交前自动检查。

本机 `local.properties` 至少需要正确的 `sdk.dir`。Go 不在脚本已有路径时，可设置 `go.executable` 或 `go.dir`；不要提交自己的本机路径。APK 输出到 `app/build/outputs/apk/alpha/debug/`。

```powershell
# 静态检查与设备测试包构建
.\gradlew.bat :app:lintAlphaDebug :app:assembleAlphaDebugAndroidTest

# 仅在无其他系统代理的专用 Android 测试设备上运行
.\gradlew.bat :app:connectedAlphaDebugAndroidTest
```

设备测试会临时修改系统代理，请使用专用测试设备。2026-12-26 独立 API 36 x86_64 模拟器上 8 项回归全部通过，Lint 0 错误，45 条警告；不等同小米电视真机通过。

## 兼容性摘要

- Android 7.0+ 是构建声明；`targetSdk 33`、`compileSdk 34` 不代表所有版本或固件均已真机验证。
- 遥控器 D-pad 优先，横屏界面；手机和平板没有独立适配验证。
- 支持范围是遵循系统 HTTP 代理的请求，UDP/QUIC 和自行联网的 App 不保证被代理。
- Geo、订阅和规则提供器依赖各自源站；内置数据库不涵盖所有配置需求。

完整矩阵、权限、外部请求及验收步骤见 [COMPATIBILITY](docs/COMPATIBILITY.md)。

## 维护与反馈

维护者：[tonygyf](https://github.com/tonygyf)。请通过 [GitHub Issues](https://github.com/tonygyf/tvproxy_app/issues/new/choose) 反馈问题，遵循[贡献说明](CONTRIBUTING.md)。已有报告、实现措施和待验证事项见[问题处理台账](docs/ISSUES.md)。

审阅项目进展请从[证据索引](docs/REVIEW_EVIDENCE.md)进入：它连接公开提交、历史发布、实现文件、构建记录和验证边界；另提供 [OpenAI 申请说明草稿](docs/OPENAI_APPLICATION.md)。

## 许可证与致谢

完整应用采用 **GNU GPL v3**，见 [LICENSE](LICENSE) 与 [NOTICE](NOTICE)。Mihomo 和 Android 内核桥接复用自 [Mihomo](https://github.com/MetaCubeX/mihomo) 与 [ClashMetaForAndroid](https://github.com/MetaCubeX/ClashMetaForAndroid)；第三方材料保留原有版权和许可。

主要定制工作包括电视界面、全局代理生命周期、订阅入口、网络诊断和恢复逻辑。完整归属、开发技能的 MIT 许可及 Geo 数据来源待核定事项见 [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES.md)。
