# 07: Extract MediaSessionController and OmniboxController + add domain JVM test suites

**What to build:** Extract PiP, YouTube, Scrobby, and `CaspianMediaService` coordination from `MainActivity` into `MediaSessionController`, extract URL bar, search routing, suggestions, and omnibox gesture handling into `OmniboxController`, and establish JVM unit test suites covering `WaveguardShield`, `BookmarkManager`, `HistoryManager`, `CaskManager`, and `AICommandRouter`.

**Blocked by:** 03: Migrate BrowserPreferences and MainActivity callers to FlowPreferences (Contract), 05: Extract WebViewBridgeDispatcher for typed Java-to-JS evaluation

**Status:** done

- [x] `MediaSessionController` owns PiP transitions, YouTube/Scrobby state sync, and media service lifecycle without UI activity bloat.
- [x] `OmniboxController` owns URL normalization, search engine routing, suggestion coordination, and omnibox gesture triggers.
- [x] `MainActivity` delegates media and omnibox responsibilities strictly to these controllers.
- [x] JVM unit test suites pass for `WaveguardShield`, `BookmarkManager`, `HistoryManager`, `CaskManager`, and `AICommandRouter` covering core domain behavior.
