# Expressive interface
- Official Material Components 1.14.0, dark Material3Expressive theme, MaterialButton and CircularProgressIndicator.
- Optional slide-to-enter per cold launch (accessible direct entry fallback); rotation preserves entry and selected destination.
- Floating pill dock, animated selected destination, gesture-enabled navigation drawer, responsive cards with installed app icons, bottom sheets for details, release notes, APK choices, development disclosures and settings.
- Elastic pull-to-refresh triggers only when at the top and not busy; refresh button remains available. The progress indicator is indeterminate for catalog refresh and determinate for downloads.
- Custom motion respects the system animator setting. Package installation verification, GitHub cache, notification worker, application ID and release signing are unchanged.

## Device verification checklist
1. Fresh launch: drag the slider, use the accessible direct entry alternative, then toggle it off in Settings and relaunch.
2. Switch dock destinations, open/close drawer via swipe/menu/back, search and rotate.
3. Pull down from the top, release below and above threshold, and refresh while offline; verify cached releases remain readable.
4. Open details and version history, inspect notes, choose APK and cancel; exercise actual verified install and self-update.
5. Check progress, notification settings, large text, gesture navigation and disabled animations.

Automated CI is required before publishing. Device checklist is not claimed to have been executed.
