# Spec: Caspian Flow Architecture Deepening & Apple HIG + HyperOS UI Redesign

**Status:** ready-for-agent

## Problem Statement

Caspian Flow has grown into a set of massive, tightly coupled monoliths (`MainActivity`, `CaspianBridge`, `BrowserLibrary`, and the Control Sheet web script) with unused GeckoView engine baggage, raw preference access scattered across the app, a leaked static background executor, permissive manifest backup settings, and `@JavascriptInterface` methods that bypass authorization checks. At the same time, the visual experience feels fragmented and non-cohesive across its screens: tinted backgrounds, harsh 1px card/pill borders, inconsistent dark-void dialogs, nested sheet-on-sheet stacks, and mismatched animations make Caspian Flow feel like a patchwork of different UI languages rather than one calm, native product.

## Solution

Deliver Caspian Flow in two gated phases:
- **Phase 1 (Architecture Deepening, Loopholes & GeckoView Removal)** strips out unused GeckoView code and dead assets, hardens manifest backup and JavaScript bridge authorization, and decomposes the core Java and WebView monoliths into deep, independently testable modules behind explicit seams.
- **Phase 2 (Cohesive Apple HIG Aesthetic + HyperOS Fluid Motion)** unifies all five screen groups—Launch & Incognito Hubs, Omnibox & Pod Menus, Tab Switcher, Control Sheet, and Bookmarks & History—under a single shared `FlowDesignTokens` contract and `FlowMotion` physics/frost engine so every surface shares pure Apple HIG Light/Dark neutral grays, accent-only palettes, borderless depth, single-sheet navigation, and interruptible HyperOS spring transitions.

## User Stories

1. As a Caspian Flow user, I want the app binary to drop unused GeckoView engine baggage, so that installs and updates are smaller and cleaner.
2. As a privacy-conscious user, I want Android auto-backup disabled for Caspian Flow, so that my browsing data and Casks session state are not silently backed up outside my control.
3. As a security-conscious user, I want every JavaScript-to-native bridge method to enforce origin and authorization checks, so that untrusted web content cannot invoke privileged browser actions.
4. As a Caspian Flow user, I want my existing settings from legacy preference files to migrate seamlessly on upgrade, so that I never lose my theme, Waveguard, SFX, or pruning configuration.
5. As a Caspian Flow user, I want preference changes (theme, SFX, Waveguard, pruner) to propagate reliably without background thread leaks, so that the app stays responsive across long sessions.
6. As a Caspian Flow user, I want to manage tabs, tab groups, multi-tab drag, and closed-tab undo reliably, so that heavy tab workflows never glitch or lose state.
7. As a Caspian Flow user, I want PiP, YouTube, Scrobby, and background media playback to remain stable during navigation and UI transitions, so that audio and video keep playing uninterrupted.
8. As a Caspian Flow user, I want omnibox URL entry, search routing, suggestions, and gestures to behave consistently, so that navigating the web feels fast and predictable.
9. As a Caspian Flow user, I want to import and export bookmarks in JSON and Netscape HTML formats without corruption, so that my library is portable across browsers.
10. As a Caspian Flow user, I want the Control Sheet to display the live app version automatically, so that version labels never drift out of sync with builds.
11. As a Caspian Flow user, I want every screen in Light Mode to use calm Apple HIG neutral grays (`#F2F2F7` grouped canvas, `#FFFFFF` inset cards) with zero tinted surface washes, so that the app feels native and effortless to read.
12. As a Caspian Flow user, I want every screen in Dark Mode to use pure Apple HIG dark surfaces (`#000000` canvas, `#1C1C1E` cards, `#2C2C2E` elevated sheets), so that Dark Mode feels cohesive and easy on the eyes.
13. As a Caspian Flow user, I want the six color palettes (`Iris`, `Tide`, `Ember`, `Fern`, `Rose`, `Slate`) to tint only interactive accents (buttons, active toggles, links, active tab rings), so that personalization never muddies surface contrast.
14. As a Caspian Flow user, I want harsh 1px card/pill borders, neon outlines, background gradients, and cluttered section-header emojis removed across the app, so that hierarchy comes cleanly from spacing, typography, and grouping.
15. As a Caspian Flow user, I want sheets, cards, and tap interactions to respond with interruptible HyperOS-style spring physics and subtle haptics, so that every gesture feels fluid and alive.
16. As a Caspian Flow user, I want opening a bottom sheet to smoothly scale the backdrop (`0.94`) with `18dp` rounded top corners and adaptive frosted blur (with a crisp translucent scrim fallback on API 26–30), so that spatial hierarchy is unmistakable on every supported Android version.
17. As a Caspian Flow user, I want the Launch Hub and Incognito Hub to follow a clean Safari Start Page layout with a translucent Cask pill, borderless search pill, clean 4-column squircle shortcuts, a single inset Continue card, and a quiet Waveguard footer, so that opening a new tab feels calm and focused.
18. As a Caspian Flow user, I want the bottom omnibox bar to be a borderless frosted floating capsule (`48dp`) paired with iOS-style vertical action menus (`44dp` rows, `0.5dp` inset dividers) that spring-morph from their anchor, so that one-handed navigation feels native.
19. As a Caspian Flow user, I want the Tab Switcher to display soft `20dp` preview cards on a neutral canvas with a subtle `2dp` accent ring on the active tab, a floating translucent bottom bar (`+`, tab count, `Done`), shared-bounds spring zoom, and swipe-to-close with undo toast, so that switching tabs feels effortless.
20. As a Caspian Flow user, I want the Control Sheet to use a single unified bottom sheet with an iOS sliding segmented control (`Engine | Tabs | Settings`), grouped inset lists, and horizontal `< Back` push navigation for Casks and Downloads instead of nested sheet-on-sheet stacks, so that settings never feel claustrophobic or stacked.
21. As a Caspian Flow user, I want Bookmarks and History unified in a single iOS-style bottom sheet with a `Bookmarks | History` segmented header, integrated rounded search bar, grouped inset rows (`48dp+` touch targets), hairline dividers, and drag-to-dismiss, so that my library matches the rest of the app.
22. As a developer or coding agent working on Caspian Flow, I want deep, focused modules behind explicit seams with fast JVM and Node test suites, so that changes can be made and verified safely within a single context window.

## Implementation Decisions

- **Engine & Dead Code Cleanup**: Remove unused GeckoView dependencies, repository declarations, Firefox engine/activity classes, dead splash/adblock/suggestion/reader artifacts, and GeckoView handoff hooks from `MainActivity`. Update the domain glossary so Caspian Flow's track reflects `Active Android (WebView)`. Set Android manifest `allowBackup` to `false`.
- **Unified Preferences Module (`FlowPreferences` + `KeyValueStore`)**: Introduce a `KeyValueStore` seam with a production `SharedPreferences` adapter (transparently migrating existing 3-file legacy preferences) and an in-memory JVM test adapter. Build `FlowPreferences` with typed keys, defaults, a lifecycle-managed serialized write queue (replacing the leaked static executor on `CaspianBridge`), and change observers for SFX, Waveguard, Theme, and Pruner. Delegate `BrowserPreferences` to `FlowPreferences` and remove scattered raw `SharedPreferences` calls from `MainActivity`.
- **Hardened Bridge (`CaspianBridge` + `BridgePorts`)**: Define domain port interfaces (`SettingsPort`, `TabPort`, `WaveguardPort`, `MediaPort`, `ExportPort`) so `CaspianBridge` depends only on ports and `BridgeSecurityPolicy`, never on concrete `MainActivity`. Route 100% of `@JavascriptInterface` methods through authorization, expose runtime app version lookup, and eliminate all `MainActivity` self-instantiations of `CaspianBridge`.
- **`MainActivity` Decomposition**: Extract four deep domain modules—`TabSwitcherController` (absorbing tab/group/drag/undo models and unifying with `TabController`, retiring the leaky tab switcher chrome helper), `MediaSessionController` (PiP, YouTube, Scrobby, media service), `OmniboxController` (URL bar, search routing, suggestions, gestures), and `WebViewBridgeDispatcher` (centralizing all Java-to-JS WebView evaluations with typed, JSON-escaped payloads).
- **Library Decomposition**: Split `BrowserLibrary` into a pure-JVM `BookmarkTransferCodec` (JSON and Netscape HTML import/export), `BookmarksSheet`, and `HistorySheet`, then remove the monolith.
- **Control Sheet Modularization & Asset Validator**: Split the Control Sheet web script into a `bridgeClient` seam plus five domain modules (`engine`, `tabs`, `waveguard`, `casks`, `updater`) coordinated by a thin bootstrap script reading the app version dynamically from the bridge. Convert the control asset build script from HTML regex patching into an asset integrity validator.
- **Unified `FlowDesignTokens` Contract**: Deepen `BrowserChrome` and synchronize shared surface CSS and Android color resources as one token source of truth covering Light/Dark neutral surfaces, borderless fills, `0.5dp` inset hairlines, text hierarchy, and six accent-only palettes (`Tide`, `Iris`, `Rose`, `Ember`, `Fern`, `Slate`). Remove all background gradients, 1px card/pill borders, neon outlines, and section-header emojis.
- **Unified `FlowMotion` Engine**: Upgrade `CaspianPhysics` and mirrored WebView CSS motion tokens with interruptible HyperOS spring presets (`SHEET_PRESENT` damping `0.86` / stiffness `420`; `CARD_MORPH` damping `0.82` / stiffness `520`; `TAP_FEEDBACK` scale `0.97`, damping `0.84` / stiffness `900` with haptics), `0.94` backdrop scale with `18dp` rounded top corners when sheets present, native render-effect blur on API 31+ (`24px` blur / `180%` saturate in WebView), and crisp translucent scrim fallback on API 26–30.
- **Five Cohesive Screen Groups**: Redesign Launch & Incognito Hubs, Bottom Omnibox Bar / Floating Pod / Action Menus, Tab Switcher, Control Sheet (single sheet with horizontal `< Back` push for Casks and Downloads), and unified Bookmarks & History sheet under `FlowDesignTokens` and `FlowMotion`.
- **Two-Phase Milestone Gating**: Verify Phase 1 and Phase 2 independently with automated tests and `Caspian Flow Dev` (`devDebug`) APKs; hold the official Caspian Flow version bump, Git tag, and release push until visual and motion sign-off on device.

## Testing Decisions

- **What Makes a Good Test**: Tests verify external behavior and contracts at module seams (authorization enforcement, preference persistence & migration, codec round-trips, JS payload escaping, tab/group state transitions, token contrast invariants, and Control Sheet UI/bridge behavior)—never internal private method call counts or brittle DOM/View implementation details.
- **Modules Under Test**:
  - JVM unit tests: `FlowPreferences` (via `InMemoryKeyValueStore`), `CaspianBridge` (including a reflection test guaranteeing every `@JavascriptInterface` method enforces `BridgeSecurityPolicy`), `WebViewBridgeDispatcher`, `TabSwitcherController`, `BookmarkTransferCodec`, `WaveguardShield`, `BookmarkManager`, `HistoryManager`, `CaskManager`, `AICommandRouter`, and `BrowserChrome` / `FlowDesignTokens` contrast checks.
  - Node tests: Control Sheet web modules tested via Node's built-in test runner against a mocked `bridgeClient`.
  - Asset integrity validation & Gradle `devDebug` APK build checks at both phase milestones.
- **Prior Art in Codebase**: Follows existing JVM unit test conventions established by `BrowserChromeTest`, `BrowserGesturesTest`, `BridgeSecurityPolicyTest`, `OriginVerifierTest`, `TrustedHubMessageHandlerTest`, `TrustedMediaMessageHandlerTest`, `WebViewSecurityPolicyTest`, `TabControllerTest`, and `TabStateRepositoryTest`.

## Out of Scope

- Migrating Caspian Flow from Java 17 / Android Views + WebView sheets to Kotlin or Jetpack Compose.
- Rewriting or modifying other Caspian products (`Caspian Mobile`, legacy Beta A/B, or Chromium/Firefox extensions).
- Publishing an official GitHub Release (`flow-release` version bump, tag, and push) prior to user sign-off on the Phase 2 `Caspian Flow Dev` APK.

## Further Notes

- After code modifications in each phase, keep the repository knowledge graph up to date.
- Built APKs remain strictly inside the gitignored Binary Seam.
