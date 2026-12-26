# v1.1.0 candidate / 下一版预览 (Published Preview)

**Status:** [Published v1.1.0 prerelease](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0), 2026-12-26; application version 1.1.0 (versionCode 3), tag source 023c21135b1bc25cc2e2c04a3bd9aeeda4de61c7. All four APKs and SHA256SUMS.txt were uploaded and GitHub digests matched the signed local files. Target-TV acceptance is still pending.

## Purpose / 目标

Improve proxy disconnect recovery on the target TV, preserve usable subscription configurations, and make D-pad navigation consistent across the connection, node, and diagnostics panels.

改善目标电视断开后的网络恢复，保留可用订阅配置，并统一连接、节点及诊断区域的遥控器交互。

## Changes / 变更

- Explicit `:0` proxy clearing with an effective-state wait before listener and tunnel shutdown.
- Ordered lifecycle commands, cancellation checks, stale-proxy recovery, and persisted connection intent.
- Corrected native listener return handling; subscription-defined listener conflicts removed.
- Validated pending subscriptions replace the configuration only after success.
- Remote-first home screen with fixed connection state, preselection before connecting, and a clear focus outline.
- Persistent warm, Apple-inspired light, and Material 3-inspired purple themes.
- Manual HTTPS latency tests with sorting and cancellation, plus download throughput for the active or preselected node.
- Dedicated network details retain domestic/egress IP, Cloudflare region, and endpoint results.
- Bilingual documentation, GPLv3 notice, and third-party attribution.

实现措施与相关问题见 [Issue ledger](../ISSUES.md)，历史源码见 [58d36ac](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4)。

## Validation / 验证

The 2026-11-30 local preview built four ABI Debug APKs and passed all eight instrumentation cases on the API 36 x86_64 emulator. Lint reported 0 errors and 62 warnings. D-pad and theme checks covered simulated 720p and 1080p layouts. The 75-inch Xiaomi display, launcher recovery, and third-party apps await target-device acceptance. [Verification evidence](../REVIEW_EVIDENCE.md#november-preview)

2026-11-30 模拟器已通过八项设备用例，目标小米电视的显示、桌面及第三方 App 断开恢复仍待验收。

## 2026-12-26 independent validation

- Rebuilt four ABI Debug APKs and the instrumentation APK with application version 1.1.0 (versionCode 3).
- Debug Lint: 0 errors, 45 warnings in the current report.
- Fresh isolated Android 16 / API 36 x86_64 emulator: all 8 instrumentation tests passed, including start/stop recovery, preservation of unrelated proxies, rejected subscription recovery, and named-node probe. The app launched at simulated 1920x1080, and D-pad input moved focus to the network-details control.
- This does not establish ARM runtime or Xiaomi TV launcher recovery; target-TV acceptance is still pending.
- The historical v1.0 published ARM64 APK matched its recorded SHA-256. All four v1.1.0 release candidate APKs are now signed and verified by Android SDK apksigner using the same certificate SHA-256: be9d016ca7671f7d6e1ce51ce6fd47920c76364edf9f3938b1e614a3bfa0a870. This establishes signing identity continuity, not physical-TV acceptance.
- The root subscription file is preserved locally byte-for-byte but has been removed from the next Git index and ignored. Existing public history has not been rewritten; the status of historical credentials remains unverified. Rotate them if they are still live.

### Signed candidate assets (2026-12-26)

Built from the working source based on bf09e91. The native version string records that pre-commit base (main_bf09e91_261226); it is not the later source snapshot commit ID. The signed candidate uses the same app ID (com.tvip.proxy) and version 1.1.0 / 3.

| APK | Bytes | SHA-256 |
| --- | ---: | --- |
| app-alpha-arm64-v8a-release.apk | 61204147 | 7dc86fd1d3ae751cd0227dbafd96084d91bb1a362d2202205deaaa54665b23ac |
| app-alpha-armeabi-v7a-release.apk | 57980599 | 7953fa2efeb988236e44807cc2753db497476dc1fe14691149198fc4075abd77 |
| app-alpha-x86-release.apk | 58762919 | f30fbb5a4315f70332d1adc85154f800e42c50deaa8fdc05ebc438cefe5152c2 |
| app-alpha-x86_64-release.apk | 65476269 | b6f670c5c5090ff18eafc16f14cd6867a3cb5aea02be9db2a2b3c6b03c7de76d |

The two bundled Geo files match the historical v1.0 APK byte-for-byte. GeoIP metadata identifies Meta-geoip0, built 2026-08-19 22:50:32 UTC; the maintainer confirmed on 2026-12-26 that the bundled resources may be redistributed and the existing artwork is theirs. The exact upstream Geo snapshot revision remains unverified. No new credential-bearing subscription is included.

## Before publication / 发布前

- Assign a consistent tag, app version, and incremented version code.
- Maintainer confirmed redistribution rights for the bundled resources and existing artwork on 2026-12-26. Historical subscription credential rotation remains advisable if those values are still valid; no new credentials are included. Exact upstream Geo snapshot revision is not independently verified.
- Add actual device results or retain an explicit preview status.
- Build, sign, verify, and hash the final release assets from a recorded source state.

Follow the [release process](../RELEASES.md#next-release). These bullets remain requirements, not completed steps.
