# Releases / 发行记录

[中文首页](../README.md) · [English README](../README.en.md) · [Changelog](../CHANGELOG.md)

Initial historical snapshot: **2026-10-21, Asia/Shanghai**. GitHub metadata and local Git refs were read without creating or changing releases. 本轮只整理真实记录和下一版草稿，没有发布新版本。

## v1.1.0 Preview (2026-12-26)

- [Published prerelease](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.1.0) (versionName 1.1.0, versionCode 3), source tag commit 023c21135b1bc25cc2e2c04a3bd9aeeda4de61c7.
- Four signed ABI APKs plus [SHA256SUMS.txt](https://github.com/tonygyf/tvproxy_app/releases/download/v1.1.0/SHA256SUMS.txt); GitHub asset digests independently matched local files.
- Same verified signing certificate as v1.0. API 36 x86_64 emulator: 8/8 tests, Lint 0 errors and 45 warnings. Physical Xiaomi TV acceptance pending.
- [Detail and checksums](releases/next-preview.md), [latest README](../README.md).

## Historical stable release / 已发布版本

| Field / 字段 | Verified value / 已核实值 |
| --- | --- |
| Release | [v1.0](https://github.com/tonygyf/tvproxy_app/releases/tag/v1.0) |
| Published | 2026-08-20 19:00:50 +08:00 (`2026-08-20T11:00:50Z`) |
| Type | Published release; not a prerelease |
| Tag source | [`a23a5d37ac4a112b5ad6c2b646c96bca9052401e`](https://github.com/tonygyf/tvproxy_app/tree/a23a5d37ac4a112b5ad6c2b646c96bca9052401e) |
| Gradle version in tag | `versionName 0.1.1`, `versionCode 2` |
| Source of metadata | [GitHub release API](https://api.github.com/repos/tonygyf/tvproxy_app/releases/tags/v1.0) |

The original release notes describe implemented node selection, connect/disconnect, and network measurements for the target Android TV constraint. They do not establish that the October recovery implementation was included or device-verified.

### Public assets / 公开资产

Digests below are **reported by GitHub's release API**, not independently recomputed from downloaded historical binaries in this pass.

| Asset / 资产 | Bytes | GitHub-reported SHA-256 |
| --- | ---: | --- |
| [arm64-v8a APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.0/app-alpha-arm64-v8a-release.apk) | 61,088,862 | `5ec8cae58f80831d47bf18ae5782e11f3841783e4359533aa22a654cb94ec3de` |
| [armeabi-v7a APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.0/app-alpha-armeabi-v7a-release.apk) | 57,848,998 | `acc120f09e4a07b016c85ab0c4982d1e78cb4fc5363260e9e0496c981cb5fd6f` |
| [x86_64 APK](https://github.com/tonygyf/tvproxy_app/releases/download/v1.0/app-alpha-x86_64-release.apk) | 65,359,128 | `45f0561d0ff3d268be727e0a5be3b9f79725f52469aa3baf53f4a01f0b7ddb95` |

No `x86` asset was listed for this release. A file named `release.apk` is not proof that its signature was checked here. No historical device-test or signing-verification result is inferred from the filenames.

## Main branch after v1.0 / 发行后的主分支

The [October implementation commit](https://github.com/tonygyf/tvproxy_app/commit/58d36ac0297c6f29d49ad01bcefc6f6a5fee6ca4) contains recovery, subscription, and UI changes. The local source and `origin/main` both pointed to this commit at the start of the documentation pass. These fixes are subsequently included in v1.1.0 Preview.

At the October snapshot, the Gradle application version was `0.1.1` / `2`. Commit titles `0.3`, `0.3.1`, `0.3.2`, and tag `v1.0` are historical labels, not a consistent application-version sequence. Do not relabel old tags or assert that local Debug APKs are the published `v1.0` binaries.

中文：保留旧标签与应用版本不一致这一事实。下一版发布时再统一版本号和单调递增的 `versionCode`，不重写过去的发布记录。

Local Debug artifact sizes and independently computed digests are in the [evidence snapshot](evidence/2026-10-21.json). They are local build evidence, not new downloadable release assets.

<a id="next-release"></a>
## Next release / 下一版

[v1.1.0 preview record](releases/next-preview.md) is published; use the checklist below for the next release.

### Publication checklist / 发布要求

1. Resolve the tracked subscription-credential review and data/artwork provenance items in the [issue ledger](ISSUES.md#tvp-007) before adding public assets.
2. Choose a version, increment `versionCode`, and freeze the exact source commit. Record any working-tree differences used to build the binary.
3. Build using the documented Windows/Android toolchain. Preserve Lint output and each device-test result; do not turn a compiled test APK into a “tests passed” statement.
4. Complete the [device acceptance matrix](COMPATIBILITY.md#device-acceptance), or publish explicitly as an unverified preview with the outstanding matrix linked.
5. Supply release signing outside the repository and verify signatures with Android SDK `apksigner`. The current Gradle release block does not configure a signing identity; successful `assembleAlphaRelease` alone is not a signed release.
6. Record SHA-256, ABI, size, source commit, application version, and the build environment for every intended asset. Provide the corresponding source, GPLv3 text, and third-party notices.
7. Publish a new immutable tag and GitHub Release with those exact notes and assets. Keep the historical `v1.0` record intact.

This checklist is the current process, not evidence that these steps have already occurred. No CI/CD pipeline or automatic release-signing service has been added or claimed.
