# Caspian Domain Glossary

This glossary is the canonical map of all Caspian products, repository zones, identifiers, staging outputs, and release tags.

## Product & Territory Map

| Product | Track | Source Directory | Adapter / Variant | Package / Add-on ID | Local Staging Directory | GitHub Release Tag |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Caspian Flow** | Active Android (WebView) | `caspian-apks/caspian-flow/` | `prod` (`prodDebug`, `prodRelease`) | `com.caspian.betac` | `versions/apks/caspian-flow/` | `Caspian-Flow-v<ver>` |
| **Caspian Flow Dev** | Dev Android (side-by-side) | `caspian-apks/caspian-flow/` | `dev` (`devDebug`, `devRelease`) | `com.caspian.betac.dev` | `versions/apks/caspian-flow/` | — |
| **Caspian Mobile** | Maintenance Android | `caspian-apks/mobile/` | `debug`, `release` | `com.caspian.ai` | `versions/apks/mobile/` | `Caspian-Mobile-v<ver>` |
| **Caspian Beta A** | Legacy Android | `caspian-apks/legacy/beta-a/` | `debug`, `release` | `com.caspian.betaa` | `versions/apks/beta-a/` | `Caspian-Beta-A-v<ver>` |
| **Caspian Beta B** | Legacy Android | `caspian-apks/legacy/beta-b/` | `debug`, `release` | `com.caspian.betab` | `versions/apks/beta-b/` | `Caspian-Beta-B-v<ver>` |
| **Caspian Extension (Chromium)** | Active Desktop Extension | `caspian-extensions/core/` + `caspian-extensions/chromium/` | Chromium MV3 | Unpacked / Web Store | `versions/extensions/chromium/` | `Caspian-Extension-v<ver>` |
| **Caspian Extension (Firefox)** | Active Desktop Extension | `caspian-extensions/core/` + `caspian-extensions/firefox/` | Firefox MV3 | `caspian-fox@extension` | `versions/extensions/firefox/` | `Caspian-Fox-Extension-v<ver>` |

## Supporting Zones

- **`assets/`**: Visual assets, store showcase images (`assets/images/amo-showcase/`, `assets/images/caspian-flow/`, `assets/images/caspian-extension/`), and Stitch design exports (`assets/stitch-designs/`).
- **`obtainium/`**: Obtainium import configurations tracking Caspian GitHub Releases (`obtainium/Caspian_Obtainium_Setup_V2.json`).
- **`scripts/`**:
  - `scripts/products.json` — Declarative product registry consumed by local and CI release scripts.
  - `scripts/release_pipeline.py` — Unified CLI for extension packaging (`package-extensions`), APK staging (`stage-apk`), and Flow version inspection (`flow-version`).
  - `scripts/cloud_build_flow.py` / `scripts/cloud_build_flow.ps1` — Interactive Cloud Build & ADB Install CLI for Caspian Flow (`pr`/`dr`/`d`/`p`, monotonic `versionCode`, ABI split selection, live `gh run watch`, artifact download, and `adb install -r`).
- **`versions/`**: **Gitignored local binary staging seam.** APKs and extension ZIPs generated locally or downloaded from GitHub Actions live under `versions/apks/<product>/` and `versions/extensions/<browser>/`, never tracked in Git.

## Architectural Terms

- **Binary Seam**: Built binaries (`*.apk`, `*.zip`), signing keystores (`*.jks`, `*.keystore`), and volatile caches stay excluded from Git so source commits remain lightweight and portable.
- **Extension Core + Adapters**: Shared popup UI, CSS, icons, content script, and RippleFrame studio live once in `caspian-extensions/core/`, while `chromium/` and `firefox/` hold only browser-specific manifests and background scripts.
- **Casks**: Multi-account isolated browser session vaults inside Caspian Flow.

## Caspian Flow Phase 1 Core Architecture Modules

- **`prefs/KeyValueStore` & `prefs/FlowPreferences`**: Testable storage interface (`SharedPreferencesStore` on Android, `InMemoryKeyValueStore` on JVM) and typed preference facade backing `BrowserPreferences`, `TabStateRepository`, `TabController`, and `MainActivity`.
- **`bridge/BridgePorts` & `bridge/MainActivityBridgeAdapter`**: Narrow capability-port interface decoupling `CaspianBridge` (`@JavascriptInterface`) from `MainActivity`, paired with 100% `BridgeSecurityPolicy` caller-origin enforcement.
- **`bridge/WebViewBridgeDispatcher`**: Thread-safe Java-to-JS script evaluator escaping payloads and dispatching callbacks into active page/control WebViews.
- **`tabs/TabSwitcherController`**: Pure controller managing tab grid/list mode, tab grouping, filter state, closed-tab undo stack, and animations.
- **`media/MediaSessionController`**: Controller + `MediaPlatform` / `AndroidMediaPlatform` seam owning `MediaSessionCompat`, `CaspianMediaService` notifications, YouTube state, artwork LRU caching, and PiP aspect/transition rules.
- **`omnibox/OmniboxController`**: Controller owning search engine cycling, URL normalization, `AICommandRouter` dispatch, deduplicated suggestion ranking, and address-bar gestures.
- **`library/BookmarkTransferCodec`, `BookmarksSheet`, `HistorySheet`**: Decomposed library sheets and HTML bookmark import/export codec.
- **`assets/control/*` (`bridgeClient`, `engine`, `tabs`, `waveguard`, `casks`, `updater`)**: Modular UMD scripts for the Control Sheet WebView, verified by `build_control_assets.py` and `app/src/test/js/control_modules.test.mjs`, hydrating app version dynamically at runtime via `bridgeClient`.
