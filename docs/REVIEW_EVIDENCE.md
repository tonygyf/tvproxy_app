# Project evidence / 项目审阅证据

[简体中文 README](../README.md) · [English README](../README.en.md) · [Application draft](OPENAI_APPLICATION.md)

Prepared **2026-10-21** for review of TV Proxy's actual development and maintenance. This index separates public history, implemented behavior, local build evidence, and outstanding device acceptance. 本页作为审阅入口，不把文档补全本身写成新发行或真机验证成果。

## Project and maintainer / 项目与维护者

| Item | Evidence / 证据 |
| --- | --- |
| Public repository | [tonygyf/tvproxy_app](https://github.com/tonygyf/tvproxy_app) |
| Maintainer identity used in project records | [tonygyf](https://github.com/tonygyf), matching the inspected Git authorship; no separate institutional identity is claimed |
| Visible source period | 2026-08-18 to 2026-10-21 in the inspected Git history |
| Source revision inspected | [`58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4`](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4) |
| Public release | [v1.0, published 2026-08-20](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.0) |
| License | [GNU GPL v3](../LICENSE), selected in this documentation session; upstream notices preserved |
| Adoption / community outcomes | No user-count, active-user, benchmark, or widespread-adoption claim is made |

The local branch and `origin/main` matched the inspected revision at the start of this work. New documentation/licensing files remain a working-tree change until the maintainer commits and pushes them. Local relative links are reviewable in this checkout; their public GitHub availability follows publication of that documentation commit.

## Engineering contribution / 工程贡献

The project's contribution is its TV-facing system integration: D-pad interaction, a global HTTP proxy lifecycle, subscription workflows, and observable diagnostics under the target firmware constraint. The Mihomo networking engine and Android bridge lineage are credited to their upstream authors rather than presented as newly authored here.

| Maintainer work | Inspectable implementation / 可检查实现 | Status |
| --- | --- | --- |
| Remote-first TV control and detail navigation | [MainActivity](../app/src/main/java/com/tvip/proxy/MainActivity.kt), [layout](../app/src/main/res/layout/activity_main.xml) | Implemented; TV/visual acceptance pending |
| Effective-state proxy shutdown | [SystemProxy](../app/src/main/java/com/tvip/proxy/SystemProxy.kt), [ProxyManager](../app/src/main/java/com/tvip/proxy/ProxyManager.kt) | Implemented; launcher recovery acceptance pending |
| Ordered lifecycle and saved intent | [ProxyService](../app/src/main/java/com/tvip/proxy/ProxyService.kt), [SettingsStore](../app/src/main/java/com/tvip/proxy/SettingsStore.kt), [BootReceiver](../app/src/main/java/com/tvip/proxy/BootReceiver.kt) | Implemented; device tests pending |
| Preserve prior subscription on failure | [fetch.go](../core/src/main/golang/native/config/fetch.go), [load.go](../core/src/main/golang/native/config/load.go) | Implemented; instrumentation compiled |
| App-owned listening ports | [process.go](../core/src/main/golang/native/config/process.go) | Implemented; native build succeeded in recorded session |
| Direct versus proxy diagnostic routes | [NetworkDiagnostics](../app/src/main/java/com/tvip/proxy/NetworkDiagnostics.kt) | Implemented; provider availability is external |
| Regression coverage | [ProxyRecoveryTest](../app/src/androidTest/java/com/tvip/proxy/ProxyRecoveryTest.kt) | Seven tests defined; APK built; not executed in recorded session |

The principal October changes are grouped in one [public commit](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4). The [changelog](../CHANGELOG.md) connects the earlier August milestones.

## Verification evidence / 验证证据

Recorded commands from the implementation session:

```powershell
.\gradlew.bat :app:compileAlphaDebugKotlin
.\gradlew.bat :app:assembleAlphaDebug
.\gradlew.bat :app:assembleAlphaDebugAndroidTest :app:lintAlphaDebug
```

| Evidence layer | Recorded result | Practical boundary / 边界 |
| --- | --- | --- |
| Kotlin/resources and native packaging | Debug artifacts exist for `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | Build success is not a device-compatibility result |
| Lint | Existing XML report inspected: 0 errors / 109 warnings | Warnings remain; no “warning-free” claim |
| Instrumentation | Seven cases; instrumentation APK built | No device-run report or passing outcome is recorded |
| Target TV acceptance | Maintainer reported the existing development setup and current subscription import work | October launcher recovery and focus behavior were not independently accepted here |
| UI evidence | Application icon and layout source are present | No current device screenshot or visual QA result has been supplied; no mock image is presented as a screenshot |

The prior investigation is preserved in [.trae](../.trae/项目检查与修复-2026-10-21.md). Local artifact bytes/digests, Lint-report digest, test definitions, and source refs are recorded in [the machine-readable snapshot](evidence/2026-10-21.json).

The snapshot independently identifies the local files inspected during this documentation pass. It does **not** assert byte-for-byte reproducibility from `58d36ac`: the build predates that commit, and the recorded native version header references the preceding `718528c`. The exact final commit-to-binary relationship should be established for the next release. No binary was rebuilt for this documentation-only work.

<a id="november-preview"></a>
## 2026-11-30 local preview / 本地预览

This local preview builds on Git revision `bf09e91` with working-tree changes. The public release history remains in the [release record](RELEASES.md).

- The home screen keeps the connection state and current or preselected node above the subscription list. It supports three saved themes. [1080p emulator screenshot](evidence/2026-11-30-tv-home.png)
- Controlled HTTP proxies carried real HTTPS requests to fixture responses. The checks covered latency success, failure and timeout, measured download throughput, cancellation, sorting, and tests while connected and disconnected. The system proxy and active selection stayed in place during the measurements. [Native measurement code](../core/src/main/golang/native/tunnel/node_probe.go)

- Built four ABI Debug APKs and the instrumentation APK. Lint reported 0 errors and 62 warnings. On the Android 16/API 36 x86_64 emulator, all eight instrumentation cases passed, including effective disconnect and established tunnel shutdown. [Device tests](../app/src/androidTest/java/com/tvip/proxy/ProxyRecoveryTest.kt)
- D-pad checks reached the last diagnostic endpoint and Back restored home focus. Theme persistence and D-pad navigation were checked at simulated 720p and 1080p. The emulator capped the requested 4K size, so the 75-inch Xiaomi display, launcher, and third-party apps await target-device acceptance. [Compatibility](COMPATIBILITY.md)

The revised home groups connection and tools into two fixed bars. With the same twelve-node test profile, the number of fully visible rows grew from 3 to 8 at 1080p and from 1 to 4 at 720p. On both sizes, D-pad navigation reached off-screen nodes and the final diagnostic endpoint, and Back restored home focus. [Revised home screenshot](evidence/2026-11-30-tv-home-table.png)

The next layout revision restored the four network summaries above separate connection/subscription and node panels. Its wider node panel still showed eight full rows at 1080p and four at 720p. D-pad movement between panels, Back focus restoration, and both node tests were verified on the emulator. [Dashboard screenshot](evidence/2026-11-30-tv-dashboard.png)

## Issue and release stewardship / 问题与发行维护

- [Issue ledger](ISSUES.md): maintainer-reported problems and source findings, with implementation responses and explicit acceptance criteria. The GitHub issues API returned no issues at the snapshot date; local IDs are not public issue numbers.
- [Release record](RELEASES.md): one verified public release, three published ABI assets, historical tag/app-version differences, and a separate unreleased draft.
- [Compatibility matrix](COMPATIBILITY.md): declared API/ABI coverage, actual build scope, permissions, traffic limitations, and device acceptance.
- [Third-party notices](../THIRD_PARTY_NOTICES.md): code lineage, root GPLv3 choice, retained MIT skill licenses, and open Geo/artwork provenance.

## AI-assisted maintenance / AI 辅助维护

The 2026-10-21 work was carried out with Codex assistance: reading the existing code and development notes, investigating proxy lifecycle and JNI contracts, preparing targeted code/test changes, running local build/static checks, and documenting their limits. The maintainer supplied the device requirements and reports and selected the project license.

Project-local [AGENTS.md](../AGENTS.md) and [skills](../.agents/skills) capture the development preferences. This account describes the recorded October assistance; the earlier history and upstream work retain their respective attribution.

## Submission package / 建议审阅材料

Use the public repository, the specific implementation commit, the historical release, this evidence index, the compatibility/issue records, and the [application statement](OPENAI_APPLICATION.md). When attaching local artifacts, include their exact digests and the source-provenance qualification above.

Exclude raw subscriptions, root `sub`, private keys, local machine settings, and unredacted diagnostic output. Resolve the credential-field review and asset-source records before the next public binary release. Real TV screenshots, firmware details, and device-test reports can be added when obtained; none are fabricated here.
