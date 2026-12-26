# Issue handling ledger / 问题处理记录

[中文首页](../README.md) · [English README](../README.en.md) · [Contributing](../CONTRIBUTING.md)

Snapshot: **2026-10-21**. The repository's [all-state GitHub issues API](https://api.github.com/repos/tonygyf/tvproxy_app/issues?state=all&per_page=100) returned an empty list in this pass. The IDs below are **local tracking IDs**, not fabricated GitHub issue numbers or closed community reports.

本台账根据维护者报告、`.trae` 记录和源码检查整理。“实现完成”表示代码有对应措施；设备行为仍需实际验收。后续建立真实 GitHub Issue 时，应在此添加真实链接。

## Overview / 总览

| Local ID | Problem / 问题 | Current status / 当前状态 |
| --- | --- | --- |
| [TVP-001](#tvp-001) | Launcher/apps fail to recover after disconnect / 断开后桌面及 App 网络不恢复 | Implementation committed; TV acceptance pending |
| [TVP-002](#tvp-002) | D-pad focus and detail scrolling / 焦点和详情滚动 | Emulator verified; TV acceptance pending |
| [TVP-003](#tvp-003) | Intermittent subscription/resource errors / 订阅及资源间歇性错误 | Failure-path changes committed; reported remote failure not currently reproduced |
| [TVP-004](#tvp-004) | Listener contract, port conflicts, and surviving tunnels / 监听契约、端口及旧隧道 | Emulator instrumentation passed; TV acceptance pending |
| [TVP-005](#tvp-005) | Device coverage and emulator execution / 设备覆盖与模拟器执行 | API 36 x86_64 emulator passed; Xiaomi TV pending |
| [TVP-006](#tvp-006) | Upstream notices and asset provenance / 上游许可及资源归属 | License/notices added; Geo/artwork provenance open |
| [TVP-007](#tvp-007) | Tracked subscription configuration / 已跟踪的订阅配置 | Maintainer review required; field validity not assessed |
| [TVP-008](#tvp-008) | Release labels versus app version / 发布标签与应用版本 | Historical difference documented; next release needs reconciliation |

<a id="tvp-001"></a>
## TVP-001 — Disconnect recovery / 断开恢复

**Source:** maintainer's report that desktop and other apps could need manual network recovery or a reboot after disconnecting; prior code and [.trae investigation](../.trae/项目检查与修复-2026-10-21.md).

**Finding:** clearing the Settings table with null is not equivalent to clearing ConnectivityService's effective proxy. Concurrent lifecycle actions could also reinstall a proxy after a disconnect request. Killing background apps did not resolve this shared cause.

**Response:** [`SystemProxy.kt`](../app/src/main/java/com/tvip/proxy/SystemProxy.kt) writes an explicit empty target, waits on `ConnectivityManager.defaultProxy`, and recognizes the application's local endpoint. [`ProxyService.kt`](../app/src/main/java/com/tvip/proxy/ProxyService.kt) orders lifecycle commands and persists connection intent. Other apps are not killed.

**Evidence:** [58d36ac](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4); tests `disconnectUpdatesSystemProxyAndClosesListener`, `rapidStartThenStopDoesNotReconnect`, `abandonedLocalProxyIsRecoveredWithoutStartingCore`, and `disconnectDoesNotEraseAnotherProxy`.

**Close when:** the target TV passes three connect/disconnect cycles while revisiting its launcher and a previously used app, without manual network reset or reboot. **Status: pending device acceptance.**

<a id="tvp-002"></a>
## TVP-002 — Remote navigation / 遥控器导航

**Source:** existing [.trae navigation notes](../.trae/功能增加-网络状态显示升级md) request a fixed top banner and focusable, independently scrollable details.

**Response:** [`MainActivity.kt`](../app/src/main/java/com/tvip/proxy/MainActivity.kt) and [`activity_main.xml`](../app/src/main/res/layout/activity_main.xml) separate the panels, retain node focus, constrain expanded detail navigation, and make Back collapse details first.

**Evidence:** August detail-navigation work in `1147d20` and October implementation in `58d36ac`. On 2026-11-30, D-pad navigation reached the final endpoint on the emulator and Back restored the originating focus. [Emulator screenshot and verification](REVIEW_EVIDENCE.md#november-preview)

**Close when:** D-pad reaches all controls and the final endpoint, switching retains node focus, and Back restores home focus on the target TV. **Status: pending device/visual acceptance.**

<a id="tvp-003"></a>
## TVP-003 — Subscription/resource errors / 订阅与资源错误

**Source:** maintainer reported intermittent previous download/Geo/image-related errors and reported that subscription import currently works. No exact historical error log was supplied; this record does not invent one.

**Response:** [`fetch.go`](../core/src/main/golang/native/config/fetch.go) checks HTTP responses, validates `config.yaml.pending`, and replaces the previous configuration after success. Existing Geo files remain bundled. The November UI displays country and Cloudflare POP as text, without a flag-image request. Diagnostics no longer combine unrelated egress/Geo records.

**Evidence:** `rejectedSubscriptionKeepsPreviousConfiguration` covers invalid/HTTP-error inputs and a valid update. It passed on the API 36 x86_64 emulator on 2026-11-30.

**Close when:** if the remote failure recurs, record the resource category, sanitized error, and configuration requirements. A successful current import does not prove every remote resource is universally reachable. **Status: failure paths implemented; historical remote condition not reproduced.**

<a id="tvp-004"></a>
## TVP-004 — Listener lifecycle / 监听生命周期

**Source:** inspection of JNI, the Go listener, and configuration loading.

**Finding:** `Clash.startHttp()` returns the listened address or null, not an error string. Subscription-defined ports can conflict with the app's port; closing a listening socket alone does not close already established CONNECT sessions.

**Response:** [`ProxyManager.kt`](../app/src/main/java/com/tvip/proxy/ProxyManager.kt) uses the correct contract and resets established tunnels after disconnect. [`process.go`](../core/src/main/golang/native/config/process.go) disables competing general ports/additional listeners.

**Evidence:** compiled native builds; `disconnectClosesEstablishedConnectTunnel`, startup cancellation, and cycle tests. **Status: emulator regression passed on 2026-11-30. Target TV acceptance is pending.**

<a id="tvp-005"></a>
## TVP-005 — Device verification / 设备验证

The October Android 36 emulator attempt failed with `0xC0000135`. On 2026-11-30, a dedicated API 36 x86_64 emulator ran all eight instrumentation tests successfully. The same preview was checked at 720p and 1080p viewport sizes.

**Next evidence:** firmware/model/API/ABI, source revision, individual instrumentation outcomes, and the [acceptance matrix](COMPATIBILITY.md#device-acceptance). **Status: open verification work, not a proven application defect.**

<a id="tvp-006"></a>
## TVP-006 — Licensing and provenance / 许可及归属

Root GPLv3 was selected by the maintainer in this documentation session, consistent with the embedded GPLv3 components. [`NOTICE`](../NOTICE), [third-party attribution](../THIRD_PARTY_NOTICES.md), and the four skills' original MIT notices were added.

The exact source/revision and required notices for the two bundled Geo snapshots and application artwork remain to be documented. Default upstream download URLs do not establish those facts. **Status: project license/identified notices documented; asset provenance open before the next public binary.**

<a id="tvp-007"></a>
## TVP-007 — Tracked configuration review / 已跟踪配置核查

The tracked root file `sub` is a subscription configuration containing eight occurrences of credential-style fields such as password/UUID/token keys. A local field-name scan did not output their values. Whether they are live, revoked, or example values was not assessed.

**Required response:** the maintainer should determine their status. If real credentials were exposed, revoke/rotate them and remove sensitive configuration from future public snapshots; historical removal requires a separately planned Git-history change. `.gitignore` alone does not untrack a committed file.

Do not include this file in review attachments or public bug reports. No credential values, node addresses, or full subscriptions are reproduced in these documents. **Status: maintainer review required; no history rewrite performed.**

<a id="tvp-008"></a>
## TVP-008 — Version traceability / 版本可追溯性

The public tag is `v1.0`, while the tagged and current Gradle files say `0.1.1` / code `2`. Historical asset metadata does not establish an exact clean-tree build recipe; the ABI-split commit follows the tag. The local native version header references `718528c`, preceding the October source commit.

**Response:** [Release records](RELEASES.md) preserve these differences; the evidence snapshot separates source inspection from binary provenance. **Close when:** a future release records one source state, matching app version, increasing version code, signing result, and asset digests. **Status: history documented; next release action pending.**

## Updating this ledger / 更新规则

Use `reported → investigated → implemented → verification pending → verified`, with exact evidence at each step. A source change or passing build does not close a device-behavior issue. Add real GitHub links when they exist; retain unresolved and superseded entries rather than rewriting progress.

### 2026-12-26 release follow-up

- TVP-006: the maintainer confirmed redistribution rights for the unchanged Geo data and ownership of the existing application artwork. Exact Geo upstream snapshot revision was not independently verified; no new Geo or artwork snapshot was introduced.
- TVP-007: the root subscription configuration was removed from the new Git snapshot and ignored, without deleting the local file or rewriting history. Rotate previously exposed credentials if they are still live. No subscription is included in the release APKs.
- TVP-008: application version 1.1.0 / versionCode 3, signed using the same verified certificate as v1.0. Target-TV acceptance is pending, so the new release is a preview.
