# OpenAI application draft / OpenAI 申请说明草稿

[Project evidence](REVIEW_EVIDENCE.md) · [English README](../README.en.md) · [中文 README](../README.md)

Prepared **2026-10-21**. This is a maintainer-reviewable application draft, not a submitted application, an award notice, or evidence of OpenAI endorsement.

## Program reference / 官方计划

OpenAI's [Codex for Open Source](https://developers.openai.com/community/codex-for-oss) page states that eligible maintainers can apply for six months of ChatGPT Pro with Codex. It invites maintainers to explain a project's ecosystem role even when it does not match the usual criteria. The page was checked on 2026-10-21; eligibility and selection are OpenAI's decisions.

官方计划说明提供六个月 Pro with Codex 的申请渠道；本项目材料用于展示实际维护工作与特定设备场景价值，不宣称已经获得资格或资助。请通过官方页面的申请入口提交，并以提交时的要求为准。

## Project facts / 项目事实

| Field | Value |
| --- | --- |
| Maintainer | tonygyf |
| Repository | https://github.com/tonygyf/tvproxy_app |
| Project | TV Proxy, an Android TV proxy-management application |
| Project license | GNU GPL v3; upstream copyrights and licenses retained |
| Published history | v1.0, 2026-08-20, three APK assets |
| Recent maintenance | [58d36ac, 2026-10-21](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4) |
| Review entry point | [Evidence index](REVIEW_EVIDENCE.md) |

## Suggested statement in English

I maintain TV Proxy, a public Android TV application built for a practical device constraint: the Xiaomi TV environment I develop for does not provide the usable VPN-service path expected by conventional Android proxy clients. TV Proxy instead coordinates an on-device HTTP proxy with Android's global proxy settings and exposes subscription import, node selection, and network diagnostics through a remote-first interface.

My maintenance work focuses on the integration that makes this usable on a television. Recent changes address proxy recovery after disconnecting, ordered start/stop behavior, stale local proxy state, preservation of a working subscription when an update fails, and D-pad focus and scrolling. The networking engine and Android bridge reuse Mihomo and the ClashMetaForAndroid lineage, with their attribution retained.

The repository has a published v1.0 release and a traceable development history. The October implementation includes seven instrumentation tests. Local builds produced Debug APKs for four ABIs and an instrumentation APK; Lint reported zero errors and 109 warnings. I distinguish these build results from device validation: Xiaomi launcher recovery and the new instrumentation cases still require recorded device runs. The evidence index links the relevant implementation, commits, release metadata, issue handling, and compatibility status.

I would use six months of ChatGPT Pro with Codex for code review, issue triage, device-regression analysis, and release preparation. My next priorities are recording the target TV's recovery and navigation results, completing the bundled-asset provenance and configuration-credential review, and producing a release with a consistent version, exact source state, verified signing, and artifact digests. Further compatibility results would be added as actual device evidence becomes available.

TV Proxy provides an inspectable reference for remote-first proxy management under an Android TV firmware constraint. I am applying on the strength of that practical integration work and its public maintenance evidence.

## 中文对照

我维护开源 Android TV 应用 TV Proxy。它服务于一个实际设备约束：我开发使用的小米电视环境没有常规 Android 代理客户端所需的可用 VPN 服务路径。因此，应用将本机 HTTP 代理与系统全局代理设置协作，并通过遥控器优先界面提供订阅、节点和网络诊断功能。

我的维护重点是电视端集成：断开后的系统代理恢复、顺序启停、残留状态清理、订阅更新失败保留旧配置，以及 D-pad 焦点和滚动。网络引擎与 Android 桥接复用 Mihomo / ClashMetaForAndroid 的已有工作，保留其归属。

仓库有已发布的 v1.0 和可追溯提交。十月实现包含七个设备测试；已有四 ABI Debug 包、测试包和 Lint 结果。材料明确区分构建与真机验收：小米桌面恢复和新增设备用例仍需记录实际执行结果。证据索引连接实现文件、提交、发布信息、问题处理和兼容性状态。

如获得六个月 Pro with Codex，我计划用于代码审阅、问题分流、设备回归分析和发行准备。近期优先记录目标电视的恢复及导航结果，核定内置资源与配置凭据状态，再形成版本、源码状态、签名与摘要一致的发行包。新增设备兼容性只依据后续实际结果记录。

TV Proxy 为特定 Android TV 固件约束下的遥控器代理管理提供可检查、可复用的实现。申请以这一实际工程价值和公开维护记录为依据。

## Before submitting / 提交前

- Commit and push the prepared documentation so public links resolve to the reviewed material.
- Check that the first-person statement matches the maintainer's own role and intended work; provide account/contact fields directly in the official form, not in the repository.
- Review [TVP-007](ISSUES.md#tvp-007) and do not attach raw subscription configuration or credentials.
- Attach real device evidence when available; otherwise retain the stated validation status.

