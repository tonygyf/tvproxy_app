# Changelog / 更新记录

[中文首页](README.md) · [English README](README.en.md) · [Release evidence](docs/RELEASES.md)

This record was reconstructed on **2026-10-21** from Git commits, existing development notes, and GitHub release metadata. Dates describe the actual source events; they are not backdated issue-resolution or test-execution claims. 本记录依据真实提交与发布信息整理，不把提交标题当成发行版本，也不补造历史验收结果。

## v1.1.0 Preview — 2026-12-26

[Published prerelease](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0). App version 1.1.0 / code 3, four ABI APKs signed with the original certificate; emulator 8/8 regression tests passed, target-TV acceptance pending.

### TV interface and node tests / 电视界面与节点实测

- Keep connection status and the current or preselected node above the D-pad navigable subscription list. Open network details separately. / 首页固定连接与节点状态，网络详情独立打开。
- Add persistent warm, Apple-inspired light, and Material 3-inspired purple themes. / 支持暖色、Apple 浅色和 Material 3 柔紫主题。
- Measure actual HTTPS latency per node or download throughput for the selected node, including before connecting. / 支持连接前逐节点测延迟和按需测下载速度，测速不改写系统代理。

### Source changes committed on 2026-10-21

Source: [58d36ac — 暂代验证](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4).

- Disconnect requests explicitly clear the local global proxy with `:0`, wait for effective system state, then close the listener and established tunnels. / 断开以系统有效状态为准，再释放监听与旧隧道。
- Connection commands are ordered; obsolete startup requests are checked after asynchronous loading. Boot recovery respects persisted connection intent. / 串行启停，处理启动取消与开机状态。
- Corrected the native HTTP-listener return-value contract; disabled subscription-defined ports/listeners that compete with application-managed listening. / 修正 JNI 返回值判断及监听冲突。
- Subscriptions validate a pending configuration before replacing the previous file; HTTP failures are rejected explicitly. / 订阅验证成功后替换，失败保留原配置。
- Reorganized TV panels and D-pad focus, retained selected-node focus, and kept expanded details independently scrollable. / 优化电视区域、焦点和详情滚动。
- Separated direct and proxy diagnostic routes and coherent Geo records; reduced remote image work. / 区分诊断链路与 Geo 来源。
- Added seven instrumentation tests and project-local development skills. / 增加七个设备用例和项目技能约定。

**Validation:** four ABI Debug APKs and the instrumentation APK were built; Lint reports 0 errors and 109 warnings. Instrumentation execution, visual acceptance, and Xiaomi launcher recovery verification are pending. These changes are **not contained in the historical v1.0 release**.

### Documentation and licensing prepared on 2026-10-21

- Clickable Simplified Chinese / English READMEs, compatibility matrix, release ledger, and issue handling history.
- Root GPLv3 license and project notice; upstream attribution and restored MIT notices for development skills.
- Review evidence index, artifact digests, and an application draft tied to recorded maintainer work.
- New GitHub issue forms and a contribution/release procedure.

These describe the documentation working tree until committed and pushed. No new release or GitHub issue was published by this documentation pass.

## v1.0 — 2026-08-20

[Published release](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.0) · [Tagged source](https://github.com/tonygyf/tvproxy_app/tree/v1.0)

- Published APK assets for `arm64-v8a`, `armeabi-v7a`, and `x86_64`.
- Release notes describe node selection, connect/disconnect, and network measurements for Android TV environments without the intended VPN-service path.
- The tagged source contains subscription import, global HTTP proxy integration, diagnostic panels, and TV navigation work from the August commits.

Tag `v1.0` points to `a23a5d3`; its Gradle application version is `0.1.1` (`versionCode 2`). This mismatch is retained as historical fact. The later ABI-split change in `068166e` is outside that tag; the original binary build working tree was not independently reconstructed here. Published asset metadata alone does not establish device tests or signing verification.

中文：保留公开发行的真实名称与源码版本差异。公开资产有三个 ABI，不将当前主分支四 ABI 构建能力追溯写成历史发布成果。

## Earlier development milestones / 早期开发里程碑

These are source milestones, not additional published releases:

| Date / 日期 | Commit / 提交 | Traceable work / 可追溯工作 |
| --- | --- | --- |
| 2026-08-18 | [7bc47b1](https://github.com/tonygyf/tvproxy_app/commit/7bc47b1853bc48ca95d41c6aba38e17a690cdcd6) | Initial project import / 项目初始导入 |
| 2026-08-19 | [51c545a](https://github.com/tonygyf/tvproxy_app/commit/51c545aacbd29dc6b64448e11c865bcf2442a6a3) | Native build integration work / 原生构建集成 |
| 2026-08-19 | [826563c](https://github.com/tonygyf/tvproxy_app/commit/826563cfa29403f3ddfd2b78a1b483b473466717) | Node handling and TV focus styles / 节点处理和 TV 焦点样式 |
| 2026-08-20 | [b06ca53](https://github.com/tonygyf/tvproxy_app/commit/b06ca538f3e941011fc786d27f92ae97cb551cd0) | NetworkDiagnostics and status/detail UI / 网络诊断与状态界面 |
| 2026-08-20 | [1147d20](https://github.com/tonygyf/tvproxy_app/commit/1147d20fc632007f529cee750570d1041fe42046) | Expanded detail navigation and startup handling / 详情导航与启动处理 |
| 2026-08-20 | [177c566](https://github.com/tonygyf/tvproxy_app/commit/177c56625ea99d2add500fff13ea9c81774cae17) | Initialization/Geo-asset integration / 初始化及 Geo 资源集成 |
| 2026-08-20 | [068166e](https://github.com/tonygyf/tvproxy_app/commit/068166e874096a154dce27bb6fa9be6980ecbf06) | ABI-specific packaging / 按 ABI 打包 |

Commit titles such as `0.3` and `0.3.1` are preserved in Git. They are not presented as independently verified release tags.
