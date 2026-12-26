# Third-party notices / 第三方归属

[中文首页](README.md) · [English README](README.en.md) · [Project license](LICENSE)

Last reviewed: **2026-10-21**. TV Proxy's combined application is distributed under GNU GPL v3. This does not replace the licenses, copyrights, or attribution requirements of included materials. 原创项目许可不覆盖或替代第三方自身许可。

## Application and embedded core

| Component / 组件 | Local evidence / 本地位置 | Upstream and license / 上游与许可 |
| --- | --- | --- |
| TV Proxy-specific integration | `app/`, project-specific changes to build and bridge code | Copyright 2026 tonygyf and respective contributors; GNU GPL v3 under root [LICENSE](LICENSE) |
| Android core bridge and shared infrastructure | `core/src/main/`, `common/`, `hideapi/`; attribution in `TvProxyApp.kt` | [MetaCubeX/ClashMetaForAndroid](https://github.com/MetaCubeX/ClashMetaForAndroid), [GPLv3 license](https://github.com/MetaCubeX/ClashMetaForAndroid/blob/main/LICENSE); Clash for Android / kr328 lineage |
| Embedded Mihomo core | `core/src/foss/golang/clash/`; local Go `replace` directives | [MetaCubeX/mihomo](https://github.com/MetaCubeX/mihomo), [included GPLv3 text](core/src/foss/golang/clash/LICENSE) |
| kcptun-derived material | `core/src/foss/golang/clash/transport/kcptun/` | [Included MIT notice](core/src/foss/golang/clash/transport/kcptun/LICENSE.md), Copyright 2016 xtaci |
| faketcp-derived material | `core/src/foss/golang/clash/transport/hysteria/conns/faketcp/` | [Included provenance note](core/src/foss/golang/clash/transport/hysteria/conns/faketcp/LICENSE) names xtaci/tcpraw with modifications; this short note is not a complete license inventory |

Mihomo is embedded through JNI and linked into the application. The application is therefore not advertised as MIT-only. All existing upstream headers and license files remain in place. AndroidX, Kotlin, coroutines, serialization, and the Go dependency graph retain their upstream terms; dependency declarations are in [Gradle's catalog](gradle/libs.versions.toml), [app Gradle configuration](app/build.gradle.kts), and the [Go module](core/src/foss/golang/go.mod).

This is an attribution inventory of identified components, not an assertion that every transitive dependency has been independently audited. Before distributing a new binary, retain notices and make the corresponding source and build instructions available under the applicable licenses.

中文：Android 桥接、公共模块与内核有明确上游来源，不能将这些代码写成全部由本项目原创。新发行应提供对应源码、构建说明并保留原有通知；本清单不冒充完整的传递依赖审计。

## Bundled Geo data / 内置 Geo 数据

Bundled files:

- [`app/src/main/assets/geoip.metadb`](app/src/main/assets/geoip.metadb)
- [`app/src/main/assets/geosite.dat`](app/src/main/assets/geosite.dat)

Git history records their addition in [177c566](https://github.com/tonygyf/tvproxy_app/commit/177c56625ea99d2add500fff13ea9c81774cae17). The embedded core's default resource configuration references [MetaCubeX/meta-rules-dat](https://github.com/MetaCubeX/meta-rules-dat), whose [repository license](https://github.com/MetaCubeX/meta-rules-dat/blob/master/LICENSE) is GPLv3 and whose data has multiple upstream sources.

**Exact provenance of the bundled binary snapshots remains to be documented.** Default download URLs do not prove the origin, release date, or license notices applicable to these particular local files. A subsequent release must record the actual source, revision/download date, checksums, and required data notices, or replace the snapshots with documented redistributable inputs. Current file digests are recorded in the [evidence snapshot](docs/evidence/2026-10-21.json).

中文：当前可核查内置文件及其加入历史，但尚不能确认其原始下载版本。不能仅凭内核默认 URL 宣称本地数据来源已完整核定。此项作为 [TVP-006](docs/ISSUES.md#tvp-006) 跟踪。

## Development skills / 开发技能

These are development instructions, not runtime dependencies in the APK. Their original MIT licenses are preserved separately:

| Local skill | Author / 作者 | Source / 来源 | Included license |
| --- | --- | --- | --- |
| `ponytail` | DietrichGebert | [Repository](https://github.com/DietrichGebert/ponytail) | [MIT](.agents/skills/ponytail/LICENSE) |
| `avoid-overkill` | 6Kmfi6HP | [Repository](https://github.com/6Kmfi6HP/avoid-overkill) | [MIT](.agents/skills/avoid-overkill/LICENSE) |
| `grill-me` | Matt Pocock | [Repository](https://github.com/mattpocock/skills) | [MIT](.agents/skills/grill-me/LICENSE) |
| `grilling` | Matt Pocock | [Repository](https://github.com/mattpocock/skills) | [MIT](.agents/skills/grilling/LICENSE) |

The project-level GPL choice does not relicense these MIT materials. `grill-me` delegates to the newer `grilling` instructions. Project-specific routing and execution rules are in [AGENTS.md](AGENTS.md).

## Names, images, and external services

Xiaomi, Android, Cloudflare, and endpoint/service names identify environments or services. They do not indicate endorsement. Network requests to third-party diagnostic and image providers are described in [COMPATIBILITY](docs/COMPATIBILITY.md#external-requests).

Application artwork is present in the repository, but no separate provenance statement for that artwork was found during this documentation pass. Its source/creation rights should be recorded alongside the Geo-data inventory before the next public binary release. No third-party branding has been added as proof of sponsorship.

## 2026-12-26 release resource confirmation

The maintainer confirmed that the existing artwork is theirs and the bundled resources may be redistributed. The two Geo files were independently verified to be byte-for-byte identical to the signed v1.0 APK; the GeoIP metadata identifies Meta-geoip0 (2026-08-19 22:50:32 UTC). This is a maintainer confirmation of redistribution rights, not an independent verification of the original upstream snapshot revision or an assignment of third-party copyrights. Existing upstream notices remain applicable.
