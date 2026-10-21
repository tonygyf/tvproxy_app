# Contributing / 贡献与问题反馈

[简体中文 README](README.md) · [English README](README.en.md)

TV Proxy focuses on Android TV proxy lifecycle and D-pad usability. Preserve the existing Android Studio workflow, upstream attribution, and testable device behavior. 项目优先修复真实电视使用问题，避免为了兼容猜测而增加无依据的重试、兜底或框架迁移。

## Reporting a problem / 反馈问题

Use a [GitHub issue form](https://github.com/tonygyf/tvproxy_app/issues/new/choose). Include:

1. App version/tag or commit, APK ABI, TV model, Android version, and firmware build.
2. A short sequence of actions and the expected/actual result.
3. Whether the failure concerns this app, the TV launcher, another app, subscription validation, or image loading.
4. For recovery problems, whether direct network operation returned after disconnect without a manual reset or reboot.

Do not paste subscription URLs, access tokens, passwords, UUIDs, node addresses, or full configuration files. If a log excerpt is needed, provide the smallest sanitized excerpt that identifies the failure. Logs are optional; repeated full logcat captures are not a default requirement.

中文：优先提供设备信息和可复现步骤。订阅问题请说明资源类别和脱敏错误，不提交完整订阅。网络恢复问题应说明桌面/其他 App 的行为，而不是只报告本应用诊断成功。

## Triage and closure / 处理与关闭

Maintainers should classify a report, connect it to the relevant implementation, record what was changed, and specify its acceptance signal. Use the [local ledger](docs/ISSUES.md) while no GitHub issue exists; add the real issue URL once created.

- A compile/Lint result validates build/static properties.
- A compiled instrumentation APK establishes test availability, not a passing test run.
- Launcher recovery, focus behavior, and firmware compatibility need results from the named device.
- Close a device-behavior issue only with those results or a precise explanation of a different resolution. Keep unresolved work visible.

不要为了材料完整而补造 Issue、关闭记录、测试结果或用户反馈。

## Making a change / 修改代码或文档

Read [AGENTS.md](AGENTS.md), the relevant `.trae` notes, and the callers of the code being changed. Keep changes within the reported behavior. The application's global proxy is not a VPN; do not claim all-traffic coverage or use process killing/network resets to hide lifecycle defects.

For app/native changes, use the recorded toolchain and appropriate targeted checks:

```powershell
.\gradlew.bat :app:assembleAlphaDebug
.\gradlew.bat :app:lintAlphaDebug :app:assembleAlphaDebugAndroidTest
```

Run `:app:connectedAlphaDebugAndroidTest` only on a dedicated test device with no other system proxy. These cases temporarily replace configuration and proxy state and attempt to restore them. A failed/aborted test may require explicit cleanup before the device returns to normal use.

For documentation-only changes, check language-switch links, local paths, anchors, source claims, and issue/release facts; rebuilding native binaries is unnecessary unless source/build changes require it.

## Pull requests / 提交说明

Describe the user-visible problem, resulting behavior, affected paths, and actual checks. Attach a device result or name the remaining device acceptance when relevant. For docs, keep Chinese and English README sections consistent and link detailed records rather than duplicating an entire maintenance log.

New or modified contributions should use the project's GNU GPL v3 terms where applicable. Preserve licenses and copyrights in upstream-derived code; do not relicense third-party materials by removing their notices. Contribution does not transfer authorship of upstream work.

## Releases / 发布

Follow [RELEASES](docs/RELEASES.md) and the [next-preview draft](docs/releases/next-preview.md). Assign a consistent version, record source state, sign and verify assets, retain notices, and publish precise acceptance status. Do not overwrite the old `v1.0` record to make it appear to contain later fixes.

Machine-local settings, signing keys, subscriptions, and credentials are not contribution artifacts. The repository's currently tracked configuration review is recorded as [TVP-007](docs/ISSUES.md#tvp-007); adding an ignore pattern alone does not repair tracked history.
