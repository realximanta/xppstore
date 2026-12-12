# XppStore

A small Android application store for public Android projects under realximanta. No Firebase, login, token, advertising, analytics, or backend. Android 11+ (API 30), target API 35. Java 17, Android framework UI, WorkManager, Gradle 8.13.

## Features

- Public GitHub Releases catalog, APK-bearing releases only; drafts excluded, prereleases selectable.
- Store, Installed and Updates tabs; search, manual refresh, all fetched release versions and APK selection.
- Installed applications matched by verified Gradle application IDs; two WireLink variants are separate entries.
- Hourly background checks for installed apps, including XppStore; opt in to Android notifications in Settings. Android may defer work; these are local notifications, not instant push.
- SHA-256 and size checks against GitHub release asset metadata, explicit repository/package allowlist, HTTPS-only downloads, signing-certificate and version-code checks, system PackageInstaller.
- On Android 12+ request unattended updates when Android permits; first installs and other restricted sessions still require system confirmation. No accessibility automation, root or permission bypass.
- No automatic installation without a user's request; first-install trust is the configured GitHub repository and its published digest, not a pinned publisher certificate. APK signing key rotation is deliberately rejected in this initial implementation.
- Downgrades require manual uninstall (may delete data); no forced downgrade or automatic uninstall.
- Stable numeric tag comparison is advisory; APK manifest versionCode determines downgrade eligibility. Nonstandard versions must be inspected manually. Unsigned or digest-less assets are not listed; debug builds require a separate warning. Only single APKs, no split bundles. Up to 1000 releases per repository; cached response on error.
- The built-in catalog is an explicit reviewed list, not arbitrary repository discovery. Add future apps in catalog.json and manifest queries.

## Build locally (Windows PowerShell)

Install JDK 17 and Android SDK 35, set ANDROID_HOME, then:
```powershell
.\gradlew.bat :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
```

## Release workflow (owner controlled)

Create and retain one production keystore. Do NOT commit it or regenerate it for every version.

```powershell
keytool -genkeypair -v -keystore xppstore-release.jks -alias xppstore -keyalg RSA -keysize 3072 -validity 10000
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\xppstore-release.jks))) | Set-Clipboard
```

In Settings > Secrets and variables > Actions, create these repository secrets:
- KEYSTORE_BASE64: the clipboard value
- KEYSTORE_PASSWORD: keystore password
- KEY_ALIAS: xppstore (or your chosen alias)
- KEY_PASSWORD: key password

Back up the keystore securely. Clear your clipboard when done. Do not share signing secrets.

1. Publish a GitHub release manually, e.g. v1.0.0, targeting the tested source commit.
2. Actions > Publish signed XppStore APK > Run workflow, choose main and enter the existing tag.
3. The workflow checks out the exact tag, derives versionCode as major*1000000+minor*1000+patch, runs lint/tests, builds with your keystore, verifies the signature and attaches XppStore-v1.0.0.apk plus SHA-256 to that release. It refuses to replace a release already containing an APK. Always increment versions.
4. For subsequent releases, use the same signing key and a higher version.

## Verification status

Source implementation and GitHub catalog audit are complete. Android CI, signed APK publication and emulator/physical-device tests are not yet verified. No release or tag is created by this initial commit. See docs/CATALOG.md and docs/TESTING.md.
