# Catalog audit — 2026-12-12

46 repositories visible through the connected owner account were checked at their root. 13 existing repositories have an app/ folder: 12 public projects and one private project excluded from the distributed app. XppStore was empty before implementation. Package IDs are taken from Android Gradle files (JDSG has nested app/app). Public releases were checked for APK assets; a tag alone is not installable.

| App | Repository | Package ID | Observed APK release |
|---|---|---|---|
| Daymark | [daymark](https://github.com/realximanta/daymark/releases) | `com.ximanta.opendiary` | v4.2.0 |
| FamPay AutoPay | [fampay-autopay](https://github.com/realximanta/fampay-autopay/releases) | `com.ximanta.autopay` | v1.0.3 |
| GitFetcher | [ximanta-gitfetcher](https://github.com/realximanta/ximanta-gitfetcher/releases) | `com.ximanta.gitfetcher` | v2.0.1 (debug only; unsigned excluded) |
| Vivo WireLink | [vivo-wirelink](https://github.com/realximanta/vivo-wirelink/releases) | `com.vivo.wirelink` | v1.4.x0-ultimate |
| Vivo WireLink Admin | [vivo-wirelink](https://github.com/realximanta/vivo-wirelink/releases) | `com.vivo.wirelink.admin` | v1.4.x0-ultimate |
| Daybell | [daybell](https://github.com/realximanta/daybell/releases) | `xyz.ximanta.daybell` | v2.0.0 |
| PDF Helper | [PDF-helper](https://github.com/realximanta/PDF-helper/releases) | `xyz.ximanta.pdfhelper` | v1.1.1 |
| Pluck | [Pluck](https://github.com/realximanta/Pluck/releases) | `xyz.ximanta.pluck` | v3.0.2 |
| JDSG College | [jdsg-college](https://github.com/realximanta/jdsg-college/releases) | `in.edu.jdsgcollege.bokakhat` | v2.0.3 |
| ReelVault | [reelvault](https://github.com/realximanta/reelvault/releases) | `com.ximanta.reelvault` | v1.2.0 |
| Xurify | [xurify](https://github.com/realximanta/xurify/releases) | `com.xurify.music` | v1.0.1 |
| Origin Guard | [origin-guard](https://github.com/realximanta/origin-guard/releases) | `com.ximanta.originguard` | v1.0.0 (ephemeral signing key) |
| RelayX | [relayx](https://github.com/realximanta/relayx/releases) | `com.relayx.app` | None yet |
| XppStore | [xppstore](https://github.com/realximanta/xppstore/releases) | `xyz.ximanta.xppstore` | None yet |

Origin Guard's README documents ephemeral keys: future releases must use a consistent signing key to support updates. Release tags can diverge from embedded APK versions; confirm each app's actual versionCode and signing identity in device QA. The store does not modify upstream repositories.
