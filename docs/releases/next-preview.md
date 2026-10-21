# Next preview / 下一版预览 — Unreleased

**Status:** release-note draft; no tag or publication date assigned. / 这是下一版发行说明草稿，不是已发布记录。

## Purpose / 目标

Improve proxy disconnect recovery on the target TV, preserve usable subscription configurations, and make D-pad navigation consistent across the connection, node, and diagnostics panels.

改善目标电视断开后的网络恢复，保留可用订阅配置，并统一连接、节点及诊断区域的遥控器交互。

## Changes / 变更

- Explicit `:0` proxy clearing with an effective-state wait before listener and tunnel shutdown.
- Ordered lifecycle commands, cancellation checks, stale-proxy recovery, and persisted connection intent.
- Corrected native listener return handling; subscription-defined listener conflicts removed.
- Validated pending subscriptions replace the configuration only after success.
- Separate direct/proxy diagnostic routes, coherent Geo records, and reduced image downloads.
- TV panel reorganization, selected-node focus retention, independent detail scrolling, and back-to-collapse.
- Seven instrumentation cases, bilingual documentation, GPLv3 notice, and third-party attribution.

实现措施与相关问题见 [Issue ledger](../ISSUES.md)，历史源码见 [58d36ac](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4)。

## Validation / 验证

Recorded local builds produced Debug APKs for four ABIs and the instrumentation APK. Lint: **0 errors / 109 warnings**. Instrumentation execution, Xiaomi launcher recovery, and visual/device acceptance remain pending. The local emulator could not start because of a Windows runtime/DLL failure.

已有构建与静态检查结果；设备测试及桌面恢复验收尚未完成，不能标注为已通过。

## Before publication / 发布前

- Assign a consistent tag, app version, and incremented version code.
- Complete credential and Geo/artwork provenance reviews.
- Add actual device results or retain an explicit preview status.
- Build, sign, verify, and hash the final release assets from a recorded source state.

Follow the [release process](../RELEASES.md#next-release). These bullets remain requirements, not completed steps.
