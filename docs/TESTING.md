# Release readiness checklist

Automated CI: debug lint, JVM tests (numeric versions and asset filtering), debug APK assembly. Run status must be inspected before release.

Manual emulator and physical device checks:
- API 26, 31, 33, 35+; vivo OriginOS specifically.
- Fresh install permission grant/denial, Android confirmation, user cancellation, background confirmation notification.
- Update app installed by XppStore; update app installed externally; self update using same production key and increasing versionCode.
- Signature mismatch, package mismatch, unsigned APK, bad checksum, interrupted download, downgrade, unsupported ABI / Android version; no app data deleted by the store.
- Installed and Updates tabs contain only catalog packages; both WireLink flavors separate.
- Empty releases, prereleases, old releases, rate limit, offline cached display, notification permission, repeated notification suppression.
- GitHub release publishing dry run / actual signed APK with owner-provided secrets.

Known initial limitations: no device tests yet; no certificate pinning or rotation support; tag comparison is advisory and unusual tags cannot be ordered; downloads are foreground initiated and do not have durable resume/progress after process death; notification permission is needed for background approval fallback; no split APK support. The fixed catalog must be maintained when new projects appear. Android may delay WorkManager scheduling.
