# Compatibility / 兼容性说明

[简体中文 README](../README.md) · [English README](../README.en.md) · [Evidence](REVIEW_EVIDENCE.md)

Updated **2026-11-30**. “Declared,” “built,” and “device verified” are separate statuses. 构建声明、编译结果与设备验收分别记录。

## Platform matrix / 平台矩阵

| Environment / 环境 | Declared behavior / 声明 | Recorded verification / 已有验证 |
| --- | --- | --- |
| Android 7.0+ / API 24+ | Minimum in `app/build.gradle.kts` | Build declaration; no complete API-by-API device matrix |
| Xiaomi Android TV | Primary development target; D-pad / landscape | Maintainer reports normal Android Studio development and subscription import; current disconnect recovery requires device acceptance |
| Other Android TVs / boxes | Requires system proxy support and ADB grant | Device-specific verification pending |
| Phones / tablets | APK may install on a matching API/ABI | No dedicated layout or interaction acceptance |
| Language / 语言 | Clickable Chinese/English project documentation | Current application UI strings are primarily Chinese; an English UI localization is not claimed |
| Android emulators | x86/x86_64 build targets | Android 16 (API 36) x86_64 emulator passed eight instrumentation tests and D-pad checks at simulated 720p and 1080p |

The project does not claim that all Xiaomi TVs lack `VpnService`. It addresses the maintainer's target device constraint. 本项目以目标设备的实际约束为设计背景，不泛化厂商系统能力。

## ABI matrix / 架构矩阵

| ABI | Main-branch Debug build | Published v1.0 asset | Device test |
| --- | --- | --- | --- |
| `arm64-v8a` | Built / 已构建 | Available | Pending |
| `armeabi-v7a` | Built / 已构建 | Available | Pending |
| `x86` | Built / 已构建 | Not listed | Pending |
| `x86_64` | Built / 已构建 | Available | API 36 emulator passed; TV hardware pending |

Select by `adb shell getprop ro.product.cpu.abilist`. A TV with a 64-bit CPU can still run a 32-bit Android userspace.

## Build hosts / 构建宿主

| Item | Current evidence / 当前依据 |
| --- | --- |
| Windows + Android Studio | Maintainer's existing development setup; local builds succeeded |
| JDK | Java/Kotlin target 17; recorded builds used JDK 17 |
| Gradle / AGP / Kotlin | Wrapper 8.10.2 / AGP 8.8.0 / Kotlin 2.1.0 in repository configuration |
| SDK / NDK | compileSdk 34, targetSdk 33, NDK 26.1.10909125 |
| CMake / Go | CMake file requires 3.22+; recorded local Go 1.25.5 |
| macOS / Linux / hosted CI | Not verified; `core/build.gradle.kts` includes Windows-specific Go and NDK discovery, so Wrapper availability alone does not imply a working native build on these hosts |

Go modules contain `go 1.20` declarations. The current embedded core has newer dependencies; no minimum-toolchain verification is claimed from that declaration alone. Prefer the recorded build environment before changing toolchains.

## Permissions and system behavior / 权限及系统行为

| Permission / setting | Purpose and condition / 用途与条件 |
| --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Subscription/core traffic and effective network/proxy information |
| `WRITE_SECURE_SETTINGS` | Global proxy writes; one-time ADB grant is required and may be restricted by firmware |
| `RECEIVE_BOOT_COMPLETED` | Restore saved connection intent; vendor autostart restrictions may affect delivery |
| Foreground service permissions | Keep the native proxy available after leaving the Activity |
| `POST_NOTIFICATIONS` | Notification visibility on supported systems depends on system permission behavior |
| Cleartext HTTP enabled | Supports existing HTTP subscriptions and the HTTP Geo endpoint; prefer trusted HTTPS subscriptions |

`KILL_BACKGROUND_PROCESSES` is no longer requested. The app does not send a forged protected proxy-change broadcast or reset Wi-Fi/Ethernet. The system is expected to apply the settings and notify other processes.

中文：ADB 授权失败时不能写代理；厂商开机限制、应用强行停止和其他 App 缓存行为需在具体设备上确认，不能通过杀桌面或重启网络宣称恢复成功。

## Traffic coverage / 流量范围

- Android global **HTTP** proxy is not an all-traffic VPN. HTTP and HTTPS CONNECT work only where the client uses the system proxy.
- UDP/QUIC, custom socket stacks, apps that ignore system proxies, and per-app proxy overrides can bypass this path.
- The local listener is on `127.0.0.1:7890`, not a LAN proxy service for other devices.
- Subscription-defined general ports and additional listeners are disabled in the current integration so the application owns listener lifecycle.
- Network-specific or independently configured proxies are not advertised as interchangeable with this application's global proxy. Disconnect recovery recognizes this app's local endpoint.

## Subscription and Geo resources / 订阅及 Geo 资源

The import path expects a configuration accepted by the embedded Clash/Mihomo parser with `proxies` or `proxy-providers`. A URL returning arbitrary node lists, HTML, or another client's format is not automatically converted. HTTP errors and invalid configurations retain the previous `config.yaml`.

`geoip.metadb` and `geosite.dat` are bundled. A configuration using `geodata-mode: true` can still require `GeoIP.dat`; rule/proxy providers can require network downloads. A successful image download does not validate a subscription, and an unavailable flag does not invalidate an otherwise working configuration.

中文：内置资源不能替代所有订阅所需数据。遇到资源下载错误时应记录资源类别和脱敏错误，不将规则静默删除或切换路由模式。

<a id="external-requests"></a>
## External requests / 外部网络请求

| Activity | Destinations / 目的地 | Information exposed to destination / 请求信息 |
| --- | --- | --- |
| Subscription and provider downloads | User-entered URL and URLs in its configuration | Normal request metadata and any credentials included in those URLs |
| Direct domestic checks | Douyin, Bilibili, WeChat resource host, Taobao | Direct-route request metadata and source IP |
| Other connectivity checks | GitHub, Telegram, X, YouTube, Google | Request metadata and IP of the route used |
| Geo / egress lookup | ByteDance-hosted Geo endpoint, ip-api.com, api.myip.com, Cloudflare Trace | Source IP and lookup request metadata |
| Country-flag images | flagcdn.com | Image request metadata and route IP |

The first-party app code inspected in this pass contains no project-operated analytics endpoint. This is not an audit guarantee for all third-party dependencies. Subscription URLs and selected nodes are saved in application preferences; downloaded configurations are stored under application-private files. Neither should be pasted into public issue reports or application evidence.

<a id="device-acceptance"></a>
## Minimum device acceptance / 最小设备验收

| Step / 步骤 | Acceptance signal / 验收标准 | Current status |
| --- | --- | --- |
| Connect → open launcher and a previously used video app → disconnect → return to both | New requests work without manually resetting network or rebooting; repeat three times | Pending |
| Start then immediately disconnect | Proxy does not reappear after startup completes | Pending |
| Disconnect then reboot | Saved manual disconnect prevents an unwanted reconnect | Pending |
| Select a node using D-pad | Focus stays on the chosen node | Pending |
| Expand details and navigate to the last endpoint; press Back | Only detail content scrolls; Back collapses details and restores banner focus | Pending |
| Run instrumentation on a dedicated test device | Record each of the seven test outcomes and attach a sanitized report | Pending |

Record TV model, firmware build, Android version, ABI, app revision, date, and result when accepting a case. Source implementation and a passing build do not close a device-acceptance row.
