# Ether Browser for Android

[![Build APK](https://github.com/drsumon200/soul-browser/actions/workflows/build-apk.yml/badge.svg?branch=main)](https://github.com/drsumon200/soul-browser/actions/workflows/build-apk.yml)

**Ether Browser** is an open-source, Zen-inspired Android browser built from the ground up using **Kotlin 2.3.0**, **Jetpack Compose**, and **Mozilla GeckoView (v150)**, featuring a custom Cosmic Zen portal logo (`ic_ethar_logo`), dual-theme (`Dark Cosmic Purple` / `Light Zen`) UI, container isolation, and full Firefox WebExtension support.

Repository: https://github.com/drsumon200/soul-browser

---

## Key Highlights & Implemented Features

### 1. Brand Identity, Searchable Settings & Redesigned Three-Dot Menu
- **Cosmic Zen Ether Logo (`ic_ethar_logo`)**: Custom adaptive squircle vector emblem featuring a violet/indigo/mint portal crescent and central compass star across the launcher icon, Zen Home header (`ZenHomePanel`), and About screen.
- **9-Category Searchable Settings (`BrowserSettingsSheet`)**: Full-height Material 3 settings sheet with instant keyword search across 9 structured categories:
  - *Home & Startup* (resume last tabs vs. open Zen Home, custom scenic cover wallpaper, default browser shortcut)
  - *Search & Bangs* (default search engine, live suggestions, omnibox calculator, custom `!<keyword>` bangs)
  - *Appearance & Theme* (visual Dark Cosmic Purple / Light Zen preview cards, Force Dark Web Content, 75%–175% Page Text Zoom slider with live preview, Reader mode typography/theme defaults)
  - *Toolbar & Gestures* (visual Top/Bottom address bar picker, Zen compact mode, swipe toolbar to switch tabs, edge swipe navigation, one-handed reachability, volume key scroll, haptic feedback)
  - *Tabs & Workspaces* (default desktop mode, User-Agent spoofing profiles, auto-archive inactive tabs, Workspaces, Containers, and Private Space App PIN)
  - *Privacy, Adblock & DoH* (tracking shield, HTTPS-Only mode, phishing guard, cross-site referrer sanitization, private clipboard auto-clear, screen-off auto-wipe, Private Space App PIN, custom adblock domain rules & hosts import, DNS-over-HTTPS)
  - *Downloads & Background Media* (foreground background media toggle, audible autoplay blocking, ask-before-download toggle, Downloads & Offline Pages links)
  - *Site Permissions & Data* (per-site permission manager with single/bulk revoke, history retention policy, Netscape HTML bookmark import/export, selective Clear Browsing Data with time ranges)
  - *About Ether Browser* (Ether logo, version/SDK/GeckoView diagnostics, Extensions shortcut, and one-tap Copy Diagnostic Summary)
- **Redesigned Three-Dot Menu (`BrowserMoreMenuDialog`)**:
  - **Header Context Strip**: SSL/security/phishing status icon and active host (or Workspace & Container pills on Home), quick URL Copy chip, live Privacy Shield tracker count pill, and pinned 1-tap Settings icon.
  - **Adaptive 5-Icon Quick-Action Strip**: Contextual page actions (`Forward`, `Bookmark`, `Save Page`, `Share`, `Reload/Stop`) while browsing, or Home shortcuts (`New Tab`, `Private`, `Bookmarks`, `History`, `Downloads`) on the Home screen.
  - **Inline Zoom & Quick-Jump Library**: `- 100% +` Page Zoom stepper (`75%–175%` with tap-to-reset), 4-tile Library hub (`Bookmarks`, `History`, `Downloads`, `Reading`) with item counts, Tabs & Spaces controls (`New Tab`, `New Private Tab`, `Workspaces`, `Containers`, `Zen Command Sidebar`), contextual Page Tools (`Find in page`, `Reader mode` + inline `Read aloud`, `Desktop site`, `Force dark web`, `Split screen view`, and expandable `More page tools`), and quick footer toggles.

### 2. Firefox Add-ons Store & `.xpi` Auto-Install
- **Firefox Add-ons Integration (`ExtensionsManagerSheet` & `WebExtensionManager`)**:
  - Ships with the built-in `soul_pro` WebExtension plus full external Firefox WebExtension management (enable/disable toggles and uninstall).
  - One-tap installation for **uBlock Origin**, **Dark Reader**, and **Privacy Badger**, a direct `.xpi` URL installer, and a **Browse Firefox Add-ons Store** (`addons.mozilla.org/en-US/android/`) button.
  - **Automatic `.xpi` Handling**: Navigating to or downloading `application/x-xpinstall` / `.xpi` links anywhere in the browser automatically intercepts the response and triggers GeckoView's extension installation prompt.

### 3. Engine, Native Containers & Private Container Lock / Masking
- **Mozilla GeckoView Core**: Independent web rendering powered by GeckoView 150 (not Android System WebView) with process-scoped `GeckoRuntime`, tracking protection, and first-party cookie isolation.
- **Multi-Account Containers**: Maps custom containers (`BrowserContainer`) to `GeckoSessionSettings.contextId`, isolating cookies, `localStorage`, `IndexedDB`, and caches across workspaces and profiles.
- **Private Container Lock & App PIN (`BiometricPrivateLock`, `AppLockPinStore`, `AppLockPinVerifyDialog`, `AppLockPinSetupDialog`)**: Private containers and tabs can be gated by Android Keyguard/Biometric authentication as well as an optional 4–8 digit salted SHA-256 **Private Space App PIN** configurable directly in Settings (`Private Space App PIN`).
- **Private Tab Masking (`VisualTabGridSheet`)**: Private tabs mask titles as `"Private Tab (Locked)"` and withhold cached thumbnails (`TabThumbnailCache` bypassed) behind a lock overlay (`"Verify to view"`) in the tab grid/list switcher.
- **Auto-Wipe & Clipboard Guard**: Automatically purges private tabs and sessions when the device screen locks (`AutoWipePrivateReceiver`) and wipes URLs copied inside private tabs after 60 seconds (`ClipboardAutoClear`).

### 4. Dual-Layer Ad, Tracker & Connection Protection
- **Network-Level Adblock Engine (`AdblockFilterEngine`)**: High-speed in-memory domain filter intercepting GeckoView's `onLoadRequest` with block counters, per-site allowlisting, custom domain rules, and hosts list importing.
- **DOM-Level Cosmetic Blocker (`WebExtensionManager`)**: Embedded `soul_pro` content scripts hiding ad containers, sponsored widgets, and cookie banners.
- **Privacy Shield Dashboard (`PrivacyDashboardSheet`)**: Real-time tracker counter badge, HTTPS-Only mode, cross-site referrer sanitization (`ReferrerSanitizer`), punycode/credential phishing guard (`PhishingUrlGuard`), and one-tap site data cleanup.
- **DNS-over-HTTPS (DoH)**: Built-in support for Cloudflare `1.1.1.1`, Quad9, AdGuard DNS, and Mullvad (`DnsOverHttpsConfig`).

### 5. Foreground Background Media Service & MediaStore Downloads
- **Foreground Background Media Service (`MediaPlaybackService` & `MediaNotificationController`)**: Dedicated Android `mediaPlayback` foreground service with partial wake lock and persistent media notification (with `Stop` action) so YouTube, audio, and video continue playing seamlessly when backgrounded or when the screen is locked.
- **MediaStore Downloads (`MainActivity` & `DownloadsManagerSheet`)**: Streams downloaded files directly into `MediaStore.Downloads.EXTERNAL_CONTENT_URI` using atomic `IS_PENDING` writes on Android 10+ (with `DownloadManager` fallback), optional "Ask before downloading" confirmation, and an in-app Downloads Manager with file sizes, delete actions, and system intent opening.
- **Full-Page Screenshots & Offline Web Archives**: Captures complete webpage pixels via `GeckoView.capturePixels()` directly to `MediaStore.Images` (`FullPageScreenshotter`) and saves offline HTML snapshots (`WebArchiveSaver`).

### 6. Zen Navigation, Split Screen, Omnibox & Reader/TTS
- **Zen Bottom Pill, Sidebar & Gestures**: Floating translucent pill navigation, horizontal workspace swipe, edge swipe back/forward (`EdgeSwipeNavigationOverlay`), one-handed reachability (`OneHandedReachContainer`), fullscreen brightness/volume video gestures (`VideoGestureOverlay`), and hardware keyboard shortcuts (`HardwareKeyDispatcher`).
- **Split-Screen Dual Browsing (`SplitViewHost` & `SplitViewController`)**: View and interact with two tabs simultaneously with a draggable ratio divider.
- **Smart Omnibox (`OmniboxCalculator`, `BangRegistry`, `SearchSuggestionClient`)**: Real-time arithmetic evaluation, built-in and custom `!<keyword>` search bangs, live search suggestions, camera QR scanner, and voice search.
- **Reader Mode & Text-to-Speech (`ReaderModeOverlay`, `PageTextToSpeech`, `FloatingTtsPlayer`)**: Distraction-free reading with font scaling, Light/Sepia/Dark themes, reading time estimates, and background TTS playback with speed controls (`1.0x`, `1.25x`, `1.5x`, `2.0x`).
- **Visual Tab Grid & Bookmarks Library (`VisualTabGridSheet`, `BookmarkLibraryDialog`, `BookmarkHtmlPort`)**: Live tab thumbnails, Normal/Private segmented tray, tab pinning, auto-archiving (`TabAutoArchiver`), Speed Dials (`SpeedDialEditorDialog`), and Netscape HTML bookmark import/export.

---

## Build & CI

Requirements: JDK 17, Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 35`, `minSdk = 26`), AGP `8.13.0`, Kotlin `2.3.0`.

```bash
# Run unit tests
gradle testDebugUnitTest

# Assemble debug APK
gradle assembleDebug

# Assemble release APK and Android App Bundle (AAB)
gradle assembleRelease
gradle bundleRelease
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

Automated CI on GitHub Actions runs unit tests, builds optimized debug/release APKs and AABs, and uploads build artifacts.

---

## License & Attribution

- GeckoView: [Mozilla GeckoView](https://mozilla.github.io/geckoview/) (MPL-2.0)
- Zen Browser Desktop: [Zen Browser](https://github.com/zen-browser/desktop) (MPL-2.0)
- Ether Browser: [Dr Sumon](https://github.com/drsumon200) (MIT / MPL-2.0 compatible)
