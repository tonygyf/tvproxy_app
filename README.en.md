<p align="center"><img src="app/src/main/ic_launcher-playstore.png" alt="TV Proxy" width="112" /></p>

<h1 align="center">TV Proxy</h1>

<p align="center">A remote-first proxy console for Android TV</p>

<p align="center"><a href="README.md">简体中文</a> · <strong>English</strong></p>

<p align="center">
  <a href="docs/COMPATIBILITY.md"><img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84" alt="Android 7.0+" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPLv3-blue" alt="GPLv3" /></a>
  <a href="https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0"><img src="https://img.shields.io/badge/preview-v1.1.0-526D82" alt="Preview v1.1.0" /></a>
</p>

TV Proxy brings subscription import, node selection, connection controls, and diagnostics to Android TV. It runs an on-device loopback HTTP proxy and updates Android's global proxy settings after a one-time ADB permission grant, with a workflow designed around a TV remote.

The project addresses the maintainer's Xiaomi TV environment, where a usable `VpnService` path is unavailable. This is a device-specific constraint, not a claim about every Xiaomi or Android TV device. Traffic coverage depends on whether each app honors Android's system HTTP proxy.

**Project status, 2026-12-26.** [v1.1.0 Preview](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0) is published (versionName 1.1.0 / versionCode 3), with the redesigned TV dashboard, three themes and pre-connection node tests. All eight emulator regression tests passed; Xiaomi TV acceptance is still pending.
<!-- tvproxy-source-version: 1.1.0 / 3 -->
<!-- tvproxy-release: v1.1.0 -->

## Navigation

| Use the project | Review maintenance |
| --- | --- |
| [Download and setup](#download-and-setup) | [Changelog](CHANGELOG.md) |
| [Features and interaction](#features-and-interaction) | [Release history and process](docs/RELEASES.md) |
| [Build and test](#build-and-test) | [Issue handling ledger](docs/ISSUES.md) |
| [Compatibility and limits](docs/COMPATIBILITY.md) | [Review evidence](docs/REVIEW_EVIDENCE.md) |
| [Contributing](CONTRIBUTING.md) | [Third-party attribution](THIRD_PARTY_NOTICES.md) |

## The problem it addresses

Managing a TV proxy combines firmware constraints with remote navigation: subscription entry is cumbersome, focus can escape expanded panels, and other apps can retain an old proxy after disconnecting. TV Proxy treats these as parts of one user workflow:

- **Operate from the television:** the home screen keeps connection status and the active or preselected node visible above the subscription list. Open network details separately and press Back to return to the previous focus.
- **Check effective system state:** disconnect writes `http_proxy=:0`, waits for the effective proxy to change, then closes the listener and existing tunnels. It does not kill other applications.
- **Preserve a working configuration:** download and validate subscriptions before replacing the configuration file.
- **Keep diagnostics distinct:** direct domestic checks, proxy egress, Cloudflare Trace, and endpoint results are separate; image downloads do not determine subscription success.

These features are included in v1.1.0 Preview. See [release history](docs/RELEASES.md) for verification limits.

![v1.1.0 TV Proxy dashboard, warm theme](docs/evidence/latest-tv-dashboard.png)

*Actual 1080p Android emulator capture, using 12 simulated nodes; selected node and remote-control focus are distinct. This is not physical-TV network test evidence.*

[Light theme](docs/evidence/latest-tv-light.png) · [Soft purple theme](docs/evidence/latest-tv-violet.png)

## Features and interaction

| Feature | Current implementation |
| --- | --- |
| Subscription import | HTTP / HTTPS configurations compatible with the embedded Clash/Mihomo core; download, resource-fetch, and validation progress |
| System proxy | On-device HTTP listener at `127.0.0.1:7890`; ordered connection commands |
| Node selection | Shows the selectable group with the most proxy nodes; choose before connecting or switch while connected |
| Node measurements | Run cancellable HTTPS latency tests and sort by result; measure download throughput for the active or preselected node |
| Appearance | Persistent warm, Apple-inspired light, and Material 3-inspired purple themes |
| State recovery | Recovery of this application's stale local proxy on re-entry; boot recovery respects saved connection intent |
| Network summaries | Direct domestic IP, proxy egress IP, Cloudflare country/POP, four domestic and five international endpoints |
| Endpoint details | HTTP results, DNS/TCP/TLS/timeout classifications, and request duration; independent detail scrolling |
| Remote navigation | Current-node indication, visible focus, retained focus after switching, and back-to-collapse |

The latency test measures HTTPS response time through each node. The download test reports Mbps from a sample of up to 8 MiB through the active or preselected node. Both tests work before connecting and leave the system proxy and active node selection in place.

Network Details shows the current path's IP, Cloudflare egress, and endpoint connectivity. Traffic coverage for other apps depends on whether they follow the system proxy.

## Download and setup

### 1. Choose an APK

Latest public version: [v1.1.0 Preview](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0). Four ABI APKs use the original v1.0 signing certificate for signature-compatible upgrades. Physical-TV validation remains pending. [SHA-256 checksums](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/SHA256SUMS.txt).

| ABI | Device environment | v1.1.0 download |
| --- | --- | --- |
| `arm64-v8a` | TVs/boxes with a 64-bit ARM Android userspace | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-arm64-v8a-release.apk) |
| `armeabi-v7a` | TVs/boxes with a 32-bit ARM Android userspace | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-armeabi-v7a-release.apk) |
| `x86` | 32-bit Intel devices or emulators | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-x86-release.apk) |
| `x86_64` | Matching emulators or devices | [APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/app-alpha-x86_64-release.apk) |

Query `adb shell getprop ro.product.cpu.abilist`; a 64-bit chipset alone does not determine which APK the Android installation supports.

### 2. Grant the permission once

After installation, run this from a computer connected to the TV:

```bash
adb shell pm grant com.tvip.proxy android.permission.WRITE_SECURE_SETTINGS
```

This is an ADB grant, not a normal runtime permission dialog. Firmware that rejects it prevents the application from configuring the global proxy.

### 3. Import and connect

1. Enter or paste a trusted HTTP / HTTPS subscription URL.
2. Import/update the subscription and wait for validation.
3. Choose a node, optionally measure latency and throughput, then connect. While connected, select a different node to switch.
4. Open Network Details to inspect the current network. Back restores the previous focus on the home screen.
5. Select Disconnect to restore the system connection.

An update takes effect after **reconnecting** if the core is running. Leaving the page keeps the foreground proxy service running and is distinct from disconnecting. A manual disconnect is persisted so boot recovery does not reconnect solely because the proxy was used previously.

## Architecture

```mermaid
flowchart LR
    Remote[TV remote] --> UI[Kotlin / XML interface]
    UI --> Service[ProxyService command queue]
    Service --> Settings[Android global proxy settings]
    Settings --> System[System applies proxy change]
    System --> Apps[Apps honoring the system proxy]
    Apps --> Local[127.0.0.1:7890]
    Local --> Core[JNI / Mihomo core]
    Core --> Network[Direct or proxied routing by configuration]
```

The app creates no VPN/TUN interface, does not take over every connection, and cannot force other applications to use the proxy.

| Directory | Responsibility |
| --- | --- |
| `app/` | Kotlin / XML TV interface, service, startup recovery, and diagnostics |
| `core/` | Android/JNI/Go bridge and embedded Mihomo core |
| `common/`, `hideapi/` | Shared context, compatibility, and hidden-API support |
| `.trae/`, `.agents/` | Development records, project rules, and development skills |
| `docs/` | Compatibility, releases, issue handling, and review evidence |

## Build and test

The recorded setup uses Android Studio, JDK 17, Gradle Wrapper 8.10.2, Android SDK 34, NDK `26.1.10909125`, and CMake 3.22+. The local build used Go `1.25.5`; a module's `go 1.20` declaration does not establish the minimum toolchain for the entire current dependency graph. Go/NDK discovery favors Windows; see [host compatibility](docs/COMPATIBILITY.md).

```powershell
git clone https://github.com/tonygyf/tvproxy_app.git
cd tvproxy_app
git config core.hooksPath .githooks
.\gradlew.bat :app:assembleAlphaDebug
```

Enable the [README maintenance Git hook](docs/README_MAINTENANCE.md) to check documentation when the UI or version changes.

Set the correct `sdk.dir` in local `local.properties`. Set `go.executable` or `go.dir` if Go is outside recognized paths. Do not commit machine-specific paths. APK output: `app/build/outputs/apk/alpha/debug/`.

```powershell
# Static checks and instrumentation APK
.\gradlew.bat :app:lintAlphaDebug :app:assembleAlphaDebugAndroidTest

# Requires a dedicated Android test device with no other system proxy
.\gradlew.bat :app:connectedAlphaDebugAndroidTest
```

Instrumentation temporarily changes the system proxy; use a dedicated test device. On 2026-12-26, all eight regression tests passed on an isolated API 36 x86_64 emulator, with 0 Lint errors and 45 warnings. This is not a physical-Xiaomi-TV acceptance result.

## Compatibility summary

- Android 7.0+ is the declared minimum. `targetSdk 33` and `compileSdk 34` do not establish coverage across every version or firmware.
- The UI is landscape and D-pad first; phones/tablets have no separate adaptation validation.
- Traffic must honor the system HTTP proxy. UDP/QUIC and apps with independent networking are not guaranteed to use it.
- Subscription, Geo, and rule resources depend on their providers; bundled databases do not satisfy every configuration.

See [COMPATIBILITY](docs/COMPATIBILITY.md) for the matrix, permissions, external requests, and acceptance steps.

## Maintenance and feedback

Maintainer: [tonygyf](https://github.com/tonygyf). Use [GitHub Issues](https://github.com/tonygyf/tvproxy_app/issues/new/choose) and the [contribution guide](CONTRIBUTING.md). The [handling ledger](docs/ISSUES.md) records existing reports, implementation responses, and outstanding verification.

Start with the [review evidence index](docs/REVIEW_EVIDENCE.md) to inspect public commits, releases, implementation files, build records, and verification status. A separate [OpenAI application draft](docs/OPENAI_APPLICATION.md) provides a factual maintainer statement.

## License and acknowledgments

The combined application is distributed under **GNU GPL v3**; see [LICENSE](LICENSE) and [NOTICE](NOTICE). The core and Android bridge reuse [Mihomo](https://github.com/MetaCubeX/mihomo) and [ClashMetaForAndroid](https://github.com/MetaCubeX/ClashMetaForAndroid). Third-party materials retain their original copyrights and licenses.

Project-specific work covers the TV interface, global proxy lifecycle, subscription entry points, diagnostics, and recovery. See [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES.md) for attribution, the development skills' MIT licenses, and outstanding Geo-data provenance work.
