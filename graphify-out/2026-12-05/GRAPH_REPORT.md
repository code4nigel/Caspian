# Graph Report - Chatgpt Pruner  (2026-12-05)

## Corpus Check
- 191 files · ~374,646 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 301 file(s) not represented in the graph (top: .xml 248, .so 15, .css 11)
- WARNING: 301 of 672 files seen (45%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 4628 nodes · 12842 edges · 328 communities (90 shown, 238 thin omitted)
- Extraction: 85% EXTRACTED · 15% INFERRED · 0% AMBIGUOUS · INFERRED: 1951 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f7028cf7`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- .isAuthorized
- MainActivity
- browser_control.js
- .playUiFeedbackSound
- CaspianBridge
- popup.js
- .addTab
- android.graphics.Canvas
- .parseAndDispatch
- MainActivityBridgeAdapter
- .bindViews
- CaspianDownloadManager
- android.webkit.WebView
- org.junit.Test
- scrobby_engine.js
- GitHubUpdateManager
- BrowserChrome
- rippleframe.js
- Override
- .flowPrefs
- .getTabById
- .restoreOpenTabsState
- AndroidMediaPlatform
- Override
- android.content.Context
- env
- WaveguardShield
- firefox/manifest.json
- CabRadialMenuView
- BookmarkTransferCodec
- HistoryManager
- cloud_build_flow.py
- steps
- CaspianBridge
- chromium/manifest.json
- ChatAdapter
- .handleMessage
- CaspianBridge
- createBridgeClient
- BrowserPanels
- MainActivity
- BookmarkManager
- FlowPreferences
- Host
- beta-a/assets/mobile_control.js
- mobile/assets/mobile_control.js
- .showBookmarksDialog
- publish-releases.sh
- TabState
- pdf_viewer.js
- MainActivity
- android.widget.LinearLayout
- speed_content.js
- android.view.View
- KeyValueStore
- re
- content.js
- CaspianWebView
- Override
- main/assets/youtube_helper.js
- PodMenu
- BrowserPreferences
- chromium/background.js
- firefox/background.js
- HostPort
- stitch-designs/caspian_ai_browser/DESIGN.md
- stitch_caspian_ai_mobile_browser/caspian_ai_browser/DESIGN.md
- stitch_dark_card/DESIGN.md
- stitch_dark_list/DESIGN.md
- Stitch_history_UI/DESIGN.md
- stitch_light_card/DESIGN.md
- stitch_light_list/DESIGN.md
- TabSwitcherController
- Override
- RecentsHorizontalScrollView
- MediaPlatform
- InMemoryHistoryStore
- Swipe
- Override
- pathlib
- .updateOmniboxState
- CaskManager
- .resolve
- main/assets/mobile_pruner.js
- FakeHost
- Host
- CloudBuildFlowTests
- .onCreate
- SearchEngine
- control_modules.test.mjs
- .isAuthorized
- MainActivity
- beta-b/assets/mobile_control.js
- 🌊 Caspian Mobile - Standalone Android Application
- .setupLiquidGlassYouTubeRemote
- generate_amo_assets.py
- TextWatcher
- WhirlpoolOverlayView.java
- browser_downloads.js
- youtube_content.js
- Caspian
- OmniboxController
- browser_settings.js
- createTabsModule
- release_pipeline.py
- createUpdaterModule
- TextWatcher
- .onTouch
- WhisperLib
- beta-a/assets/youtube_helper.js
- beta-b/assets/mobile_pruner.js
- mobile/assets/youtube_helper.js
- .runOnUi
- CaspianBridge
- beta-a/assets/mobile_pruner.js
- mobile/assets/mobile_pruner.js
- .evaluateControlSheetJs
- createCasksModule
- 🌊 Caspian Mobile - Standalone Android Application
- createEngineModule
- Palette
- 01-remove-geckoview-dead-code-and-harden-manifest.md
- 03-migrate-browser-preferences-and-main-activity-callers.md
- WebViewBridgeDispatcher
- 06-extract-tab-switcher-controller.md
- 08-decompose-browser-library.md
- 09-modularize-control-sheet-scripts-and-verify-phase-1.md
- 11-upgrade-flow-motion-engine.md
- 12-redesign-launch-and-incognito-hubs.md
- 13-redesign-omnibox-pod-and-action-menus.md
- 14-redesign-tab-switcher.md
- 15-redesign-control-sheet-unified-navigation.md
- 16-redesign-bookmarks-and-history-sheet.md
- 17-phase-2-verification-and-dev-signoff.md
- MediaSessionController
- createWaveguardModule
- StreamCallback
- .fetchAvailableModels
- com.caspian.betac.security.TrustedMediaMessageHandler.MediaMessageCallback

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 529 edges
2. `CaspianBridge` - 189 edges
3. `MainActivityBridgeAdapter` - 169 edges
4. `MainActivity` - 114 edges
5. `MainActivity` - 114 edges
6. `MediaSessionController` - 68 edges
7. `CaspianBridge` - 67 edges
8. `CaspianBridge` - 67 edges
9. `TabSwitcherController` - 66 edges
10. `SettingsPort` - 65 edges

## Surprising Connections (you probably didn't know these)
- `10: Establish unified FlowDesignTokens contract across Native Android and WebView` --references--> `BrowserChromeTest`  [INFERRED]
  .scratch/caspian-flow-redesign/issues/10-establish-unified-flow-design-tokens.md → caspian-apks/caspian-flow/app/src/test/java/com/caspian/betac/browser/BrowserChromeTest.java
- `Caspian Flow Phase 1 Core Architecture Modules` --references--> `MediaPlatform`  [INFERRED]
  GLOSSARY.md → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/media/MediaSessionController.java
- `Caspian Flow Phase 1 Core Architecture Modules` --references--> `CaspianMediaService`  [INFERRED]
  GLOSSARY.md → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/CaspianMediaService.java
- `02: Introduce FlowPreferences behind KeyValueStore seam (Expand)` --references--> `KeyValueStore`  [INFERRED]
  .scratch/caspian-flow-redesign/issues/02-introduce-flow-preferences-behind-key-value-store.md → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/prefs/KeyValueStore.java
- `Implementation Decisions` --references--> `KeyValueStore`  [INFERRED]
  .scratch/caspian-flow-redesign/spec.md → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/prefs/KeyValueStore.java

## Import Cycles
- None detected.

## Communities (328 total, 238 thin omitted)

### Community 2 - "browser_control.js"
Cohesion: 0.06
Nodes (77): applyCustomBg(), applyCustomGradient(), applyInterfaceDensity(), attachHarborCardListeners(), autoFetchHarborFavicon(), closeControlCasksModal(), closeHarborEditorModal(), closeHarborModal() (+69 more)

### Community 4 - ".playUiFeedbackSound"
Cohesion: 0.07
Nodes (4): View.OnTouchListener, View.OnTouchListener, View.OnTouchListener, View.OnTouchListener

### Community 5 - "CaspianBridge"
Cohesion: 0.05
Nodes (3): CaspianBridge, View.OnTouchListener, View.OnTouchListener

### Community 6 - "popup.js"
Cohesion: 0.05
Nodes (60): accentPicker, applyFontScale(), applyPopupMotion(), applyUiZoom(), DEFAULT_PRESETS, DEFAULTS, DEV_FACTS, dock (+52 more)

### Community 7 - ".addTab"
Cohesion: 0.09
Nodes (5): TabControllerDeviceTest, TabController, TabEventListener, TabGroupState, TabControllerTest

### Community 10 - "android.graphics.Canvas"
Cohesion: 0.14
Nodes (3): SpeechWaveformView, SpeechWaveformView, SpeechWaveformView

### Community 11 - ".parseAndDispatch"
Cohesion: 0.17
Nodes (3): TrustedMediaMessageHandler, MediaMessageCallback, TrustedMediaMessageHandlerTest

### Community 13 - ".bindViews"
Cohesion: 0.10
Nodes (6): BrowserGestures.Listener, View.OnTouchListener, View.OnTouchListener, View.OnTouchListener, View.OnTouchListener, OnTouchListener

### Community 17 - "CaspianDownloadManager"
Cohesion: 0.10
Nodes (5): CaspianDownloadManager, DownloadItem, DownloadListener, DownloadTask, CaspianDownloadManager.DownloadListener

### Community 18 - "android.webkit.WebView"
Cohesion: 0.05
Nodes (14): WebViewClient, WebViewClient, WebChromeClient, WebChromeClient, WebViewClient, Runnable, WebViewClient, WebViewClient (+6 more)

### Community 20 - "org.junit.Test"
Cohesion: 0.09
Nodes (5): BrowserChromeTest, BrowserGesturesTest, TrustedHubMessageHandlerTest, WebViewSecurityPolicyTest, 10: Establish unified FlowDesignTokens contract across Native Android and WebView

### Community 21 - "scrobby_engine.js"
Cohesion: 0.14
Nodes (26): authenticateWithToken(), callLastFm(), cleanTrackInfo(), disconnect(), emitState(), generateSignature(), getRecentScrobbles(), getSettings() (+18 more)

### Community 22 - "GitHubUpdateManager"
Cohesion: 0.19
Nodes (4): GitHubUpdateManager, DownloadCallback, UpdateCheckCallback, UpdateInfo

### Community 24 - "rippleframe.js"
Cohesion: 0.11
Nodes (43): applyBlurToRegion(), applyCrop(), cancelCropMode(), clearStoredCaptures(), createPdfBlobFromImage(), drawArrow(), fitToScreen(), generatePDF() (+35 more)

### Community 26 - "Override"
Cohesion: 0.08
Nodes (3): InMemoryKeyValueStore, SharedPreferencesStore, RawSharedPreferencesAdapter

### Community 27 - ".flowPrefs"
Cohesion: 0.07
Nodes (6): View.OnTouchListener, View.OnTouchListener, View.OnTouchListener, View.OnTouchListener, Runnable, Editor

### Community 32 - "AndroidMediaPlatform"
Cohesion: 0.05
Nodes (6): CaspianMediaService, LocalBinder, AndroidMediaPlatform, BroadcastReceiver, MediaSessionCompat.Callback, 07: Extract MediaSessionController and OmniboxController + add domain JVM test suites

### Community 36 - "Override"
Cohesion: 0.07
Nodes (8): WebChromeClient, WebChromeClient, WebViewClient, Runnable, android.text.TextWatcher, RecognitionListener, android.view.TextureView.SurfaceTextureListener, Runnable

### Community 37 - "android.content.Context"
Cohesion: 0.18
Nodes (3): CaspianPdfExporter, FormattedBlock, OnPdfGeneratedCallback

### Community 38 - "env"
Cohesion: 0.05
Nodes (40): default, description, required, type, name, runs-on, steps, ABIS (+32 more)

### Community 39 - "WaveguardShield"
Cohesion: 0.10
Nodes (3): WaveguardShield, OnUpdateListener, WaveguardShieldTest

### Community 41 - "firefox/manifest.json"
Cohesion: 0.06
Nodes (34): action, default_icon, default_popup, background, scripts, browser_specific_settings, gecko, gecko_android (+26 more)

### Community 42 - "CabRadialMenuView"
Cohesion: 0.12
Nodes (5): PodGestures, CabRadialMenuView, AnimatorListenerAdapter, OnRadialActionSelectedListener, ShortcutItem

### Community 43 - "BookmarkTransferCodec"
Cohesion: 0.17
Nodes (4): BookmarkTransferCodec, Document, Entry, BookmarkTransferCodecTest

### Community 44 - "HistoryManager"
Cohesion: 0.12
Nodes (5): HistoryManager, Clock, HistoryEntry, HistoryStore, HistoryManagerTest

### Community 45 - "cloud_build_flow.py"
Cohesion: 0.20
Nodes (11): build_adb_install_cmd(), bump_version_code(), _check_workflow_registered(), _commit_and_push_branch(), _current_branch(), _detect_device_abi(), _dispatch_and_find_run(), main() (+3 more)

### Community 46 - "steps"
Cohesion: 0.07
Nodes (29): concurrency, cancel-in-progress, group, CASPIAN_KEY_ALIAS, CASPIAN_KEY_PASSWORD, CASPIAN_KEYSTORE_B64, CASPIAN_KEYSTORE_PASSWORD, GH_TOKEN (+21 more)

### Community 49 - "chromium/manifest.json"
Cohesion: 0.08
Nodes (26): action, default_icon, default_popup, background, service_worker, commands, reset-colors, toggle-feature (+18 more)

### Community 50 - "ChatAdapter"
Cohesion: 0.21
Nodes (3): ChatAdapter, ChatViewHolder, ChatMessage

### Community 55 - "createBridgeClient"
Cohesion: 0.15
Nodes (40): createBridgeClient(), addWaveguardWhitelist(), assignTabToGroup(), call(), callFirst(), checkForUpdates(), closeTab(), convertTempChat() (+32 more)

### Community 58 - "BrowserPanels"
Cohesion: 0.19
Nodes (5): BrowserPanels, Destination, DOWNLOADS, SHEET, FlowMotionTest

### Community 59 - "MainActivity"
Cohesion: 0.04
Nodes (5): CaspianBridge, MainActivity, View.OnTouchListener, View.OnTouchListener, TabItem

### Community 60 - "BookmarkManager"
Cohesion: 0.15
Nodes (3): BookmarkManager, BookmarkItem, BookmarkManagerTest

### Community 61 - "FlowPreferences"
Cohesion: 0.11
Nodes (10): FlowPreferences, ChangeListener, Domain, GENERAL, PRUNER, SFX, THEME, WAVEGUARD (+2 more)

### Community 63 - "beta-a/assets/mobile_control.js"
Cohesion: 0.18
Nodes (18): applyCustomBg(), applyCustomGradient(), getSFXFileForType(), handleCreateNewTab(), openGroupOptionsMenu(), openTabOptionsMenu(), playSFX(), renderOpenTabs() (+10 more)

### Community 64 - "mobile/assets/mobile_control.js"
Cohesion: 0.18
Nodes (18): applyCustomBg(), applyCustomGradient(), getSFXFileForType(), handleCreateNewTab(), openGroupOptionsMenu(), openTabOptionsMenu(), playSFX(), renderOpenTabs() (+10 more)

### Community 68 - "publish-releases.sh"
Cohesion: 1.00
Nodes (3): publish_flow_release(), run_with_retry(), publish-releases.sh script

### Community 69 - "TabState"
Cohesion: 0.12
Nodes (5): TabController.TabEventListener, TabState, TabStateRepository, SessionSnapshot, TabStateRepositoryTest

### Community 70 - "pdf_viewer.js"
Cohesion: 0.23
Nodes (20): calculateFitWidthScale(), cancelAllRenderTasks(), clearSearchHighlights(), createPagePlaceholders(), executeSearch(), hideAiMenu(), init(), jumpToPage() (+12 more)

### Community 71 - "MainActivity"
Cohesion: 0.06
Nodes (4): MainActivity, WebViewClient, ViewTreeObserver.OnGlobalLayoutListener, TabItem

### Community 73 - "android.widget.LinearLayout"
Cohesion: 0.11
Nodes (7): BrowserActionMenu, Action, ScrollView, BrowserChoiceWindow, FloatingBrowserWindow, View.OnTouchListener, FrameLayout

### Community 74 - "speed_content.js"
Cohesion: 0.25
Nodes (18): applySpeedToAllMedia(), clearSpeedHud(), cycleToNextSpeed(), enforceRate(), findAllMediaElements(), injectHudStyles(), isEditingText(), loadConfig() (+10 more)

### Community 76 - "android.view.View"
Cohesion: 0.11
Nodes (4): FlowMotion, ViewOutlineProvider, SpringPreset, CaspianPhysics

### Community 78 - "re"
Cohesion: 0.24
Nodes (6): is_external_ref(), main(), validate_control_assets(), bump_gradle_version(), main(), run_cmd()

### Community 80 - "content.js"
Cohesion: 0.24
Nodes (14): applyTurbo(), checkAndRestoreTransferContext(), clearAllPruning(), domObserver, extractConversationData(), getChatTitle(), getTopLevelTurns(), isSiteDisabled() (+6 more)

### Community 83 - "main/assets/youtube_helper.js"
Cohesion: 0.19
Nodes (10): attachVideoListeners(), cleanYouTubeData(), dispatchScrobbyState(), executeFastForwardSkip(), handleSettingsInteraction(), postCaspianMediaMessage(), reparentFsMenus(), scheduleAdFallbackTick() (+2 more)

### Community 87 - "chromium/background.js"
Cohesion: 0.18
Nodes (13): attachFlowSpeed(), captureTabWithQuotaRetry(), CHAT_MATCHES, FEATURE_SCRIPT_IDS, featureScriptSync, performRippleFrameCapture(), refreshFeatureScripts(), saveCaptureToDB() (+5 more)

### Community 88 - "firefox/background.js"
Cohesion: 0.18
Nodes (13): attachFlowSpeed(), captureRippleFrameTab(), CHAT_MATCHES, FEATURE_SCRIPT_IDS, featureScriptSync, performRippleFrameCapture(), refreshFeatureScripts(), saveCaptureToDB() (+5 more)

### Community 90 - "stitch-designs/caspian_ai_browser/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 91 - "stitch_caspian_ai_mobile_browser/caspian_ai_browser/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 92 - "stitch_dark_card/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 93 - "stitch_dark_list/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 94 - "Stitch_history_UI/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 95 - "stitch_light_card/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 96 - "stitch_light_list/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 97 - "TabSwitcherController"
Cohesion: 0.07
Nodes (6): TabSwitcherController, ClosedTabRecord, MultiTabDragState, TabGroup, TabItem, TabSwitcherControllerTest

### Community 98 - "Override"
Cohesion: 0.02
Nodes (16): MediaSessionController.Host, OmniboxController.Host, WebChromeClient, CabRadialMenuView.OnRadialActionSelectedListener, TextWatcher, TextWatcher, TextWatcher, SeekBar.OnSeekBarChangeListener (+8 more)

### Community 102 - "Swipe"
Cohesion: 0.15
Nodes (9): BrowserGestures, Listener, Swipe, DOWN, LEFT, NONE, RIGHT, UP (+1 more)

### Community 105 - ".updateOmniboxState"
Cohesion: 0.06
Nodes (3): View.OnTouchListener, View.OnTouchListener, TextWatcher

### Community 106 - "CaskManager"
Cohesion: 0.25
Nodes (3): CaskManager, CaskItem, CaskManagerTest

### Community 107 - ".resolve"
Cohesion: 0.24
Nodes (3): AICommandRouter, RouteResult, AICommandRouterTest

### Community 108 - "main/assets/mobile_pruner.js"
Cohesion: 0.35
Nodes (9): applyPruningDirect(), clearAllPruning(), ensurePrunerStyles(), findVisibleCenterTurnIndex(), getTopLevelTurns(), initObserver(), loadState(), onScrollHandler() (+1 more)

### Community 112 - "CloudBuildFlowTests"
Cohesion: 0.12
Nodes (5): default_commit_message(), parse_abi_choice(), parse_variant(), parse_version_choice(), CloudBuildFlowTests

### Community 114 - ".onCreate"
Cohesion: 0.20
Nodes (3): WebViewClient, WebViewClient, ViewTreeObserver.OnGlobalLayoutListener

### Community 115 - "SearchEngine"
Cohesion: 0.17
Nodes (5): SearchEngine, BING, BRAVE, DUCKDUCKGO, GOOGLE

### Community 117 - "control_modules.test.mjs"
Cohesion: 0.12
Nodes (9): controlDir, { createBridgeClient }, { createCasksModule }, { createEngineModule }, { createTabsModule }, { createUpdaterModule }, { createWaveguardModule }, __dirname (+1 more)

### Community 118 - ".isAuthorized"
Cohesion: 0.06
Nodes (23): BridgeSecurityPolicy, Category, LOCAL_UI, PDF_VIEWER, PUBLIC, TRUSTED_AI, TRUSTED_MEDIA, OriginVerifier (+15 more)

### Community 120 - "beta-b/assets/mobile_control.js"
Cohesion: 0.33
Nodes (6): renderOpenTabs(), restoreSavedSettings(), setTheme(), syncAppVersion(), syncHostPageTheme(), updateDebugRecUI()

### Community 121 - "🌊 Caspian Mobile - Standalone Android Application"
Cohesion: 0.22
Nodes (8): Build Command, 🛠️ Building From Source, 🌊 Caspian Mobile - Standalone Android Application, 🎨 Design Fusion System, 📱 Key Features, Prerequisites, 🔒 Privacy Guarantee, 📁 Repository Structure

### Community 125 - "generate_amo_assets.py"
Cohesion: 0.29
Nodes (5): create_caspian_flow_icon(), create_round_icon(), backdrop(), main(), place()

### Community 129 - "WhirlpoolOverlayView.java"
Cohesion: 0.06
Nodes (3): WhirlpoolOverlayView, AnimatorListenerAdapter, DrawingView

### Community 131 - "browser_downloads.js"
Cohesion: 0.50
Nodes (7): formatDownloadBytes(), getFileCategoryInfo(), initDownloadManagerUI(), refreshDownloadsList(), renderDownloadsUI(), switchDownloadsTab(), updateDownloadsBadge()

### Community 132 - "youtube_content.js"
Cohesion: 0.50
Nodes (6): applyYouTubeOptimizations(), injectStyles(), queueApply(), refreshEngineState(), startEngine(), stopEngine()

### Community 134 - "Caspian"
Cohesion: 0.05
Nodes (34): 1. Real-Time AI Chat DOM Pruning, 2. Temporary Chat Vault & Session Converter, 3. Flow Speed: Universal Media Playback Controller, 4. YouTube Customisation, 5. RippleFrame: Full-Page Screenshot & Annotation Studio, Caspian for Firefox (Mozilla Firefox Browser Extension), Highlights & Features, How to Install in Firefox (+26 more)

### Community 135 - "OmniboxController"
Cohesion: 0.27
Nodes (3): OmniboxController, SuggestionItem, OmniboxControllerTest

### Community 136 - "browser_settings.js"
Cohesion: 0.38
Nodes (4): filterSettings(), matchesTerms(), refreshPreferences(), updateAppearanceMode()

### Community 137 - "createTabsModule"
Cohesion: 0.17
Nodes (8): createTabsModule(), assignTab(), createGroup(), getOpenTabs(), reloadTabGroups(), undoCloseTab(), updateUndoButtonState(), parseArraySafe()

### Community 138 - "release_pipeline.py"
Cohesion: 0.19
Nodes (8): main(), _collect_extension_files(), load_products(), main(), package_extensions(), parse_gradle_version(), stage_apk(), ReleasePipelineTests

### Community 139 - "createUpdaterModule"
Cohesion: 0.31
Nodes (8): createUpdaterModule(), getState(), onUpdateCheckError(), onUpdateCheckResult(), onUpdateDownloadComplete(), onUpdateDownloadError(), onUpdateDownloadProgress(), setStatusSub()

### Community 157 - "beta-b/assets/mobile_pruner.js"
Cohesion: 0.52
Nodes (6): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), queryShadowSelectorAll(), startObserver()

### Community 161 - "CaspianBridge"
Cohesion: 0.05
Nodes (5): BridgePorts, ExportPort, MediaPort, WaveguardPort, 04: Decouple CaspianBridge via BridgePorts and enforce 100% BridgeSecurityPolicy auth

### Community 162 - "beta-a/assets/mobile_pruner.js"
Cohesion: 0.60
Nodes (5): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), startObserver()

### Community 164 - "mobile/assets/mobile_pruner.js"
Cohesion: 0.60
Nodes (5): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), startObserver()

### Community 169 - "createCasksModule"
Cohesion: 0.36
Nodes (7): createCasksModule(), applyNormalized(), createCask(), getState(), onCaspianCasksUpdated(), refreshCasks(), normalizeCasksPayload()

### Community 174 - "🌊 Caspian Mobile - Standalone Android Application"
Cohesion: 0.40
Nodes (4): 🌊 Caspian Mobile - Standalone Android Application, 🎨 Design Fusion System, 📱 Features, 📁 Repository Structure (Decoupled Android App)

### Community 177 - "createEngineModule"
Cohesion: 0.24
Nodes (5): createEngineModule(), formatVersionLabel(), getState(), hydrateAppVersion(), syncPrunerSettingsFromNative()

### Community 179 - "Palette"
Cohesion: 0.25
Nodes (7): Palette, EMBER, FERN, IRIS, ROSE, SLATE, TIDE

### Community 184 - "WebViewBridgeDispatcher"
Cohesion: 0.10
Nodes (6): WebViewBridgeDispatcher, ScriptEvaluator, ScriptEvaluator, WebViewBridgeDispatcherTest, RecordingEvaluator, 05: Extract WebViewBridgeDispatcher for typed Java-to-JS evaluation

### Community 212 - "createWaveguardModule"
Cohesion: 0.36
Nodes (7): createWaveguardModule(), addWhitelist(), getState(), removeWhitelist(), syncWaveguardUI(), parseArraySafe(), parseObjectSafe()

### Community 215 - ".fetchAvailableModels"
Cohesion: 0.36
Nodes (3): ChatGPTApiClient, ModelItem, ModelsCallback

## Knowledge Gaps
- **28 isolated node(s):** `SHEET`, `DOWNLOADS`, `DOWN`, `LEFT`, `NONE` (+23 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 762 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **238 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MainActivity` connect `MainActivity` to `WhirlpoolOverlayView.java`, `.playUiFeedbackSound`, `.addTab`, `MainActivityBridgeAdapter`, `.bindViews`, `betac/MainActivity.java`, `CaspianDownloadManager`, `android.webkit.WebView`, `CaspianDownloadManager.java`, `GitHubUpdateManager`, `BrowserChrome`, `.flowPrefs`, `.getTabById`, `.restoreOpenTabsState`, `.getWhisperModelFile`, `betaa/MainActivity.java`, `WaveguardShield`, `.getYouTubeTab`, `.evaluateControlSheetJs`, `CabRadialMenuView`, `HistoryManager`, `.getOmniboxMenuStyle`, `.hasAnyYouTubeTab`, `betaa/CaspianBridge.java`, `BrowserPanels`, `BookmarkManager`, `Host`, `com.caspian.betac.security.TrustedMediaMessageHandler.MediaMessageCallback`, `.showBookmarksDialog`, `android.widget.LinearLayout`, `android.view.View`, `CaspianWebView`, `MediaSessionController`, `BrowserPreferences`, `com.caspian.betac.prefs.FlowPreferences`, `Override`, `RecentsHorizontalScrollView`, `MediaPlatform`, `Swipe`, `.updateOmniboxState`, `Host`, `SearchEngine`, `BookmarksSheet.java`, `.setupLiquidGlassYouTubeRemote`, `.clampsPiPAspectRatioAndDispatchesScrobbyAndLoggerActions`?**
  _High betweenness centrality (0.211) - this node is a cross-community bridge._
- **What connects `SHEET`, `DOWNLOADS`, `DOWN` to the rest of the system?**
  _28 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `.isAuthorized` be split into smaller, more focused modules?**
  _Cohesion score 0.03403361344537815 - nodes in this community are weakly interconnected._
- **Why does `MainActivityBridgeAdapter` connect `MainActivityBridgeAdapter` to `.isAuthorized`, `CaspianBridge`, `.getWhisperModelFile`, `MainActivity`, `.evaluateControlSheetJs`, `WaveguardShield`, `.getInstance`, `.getOmniboxMenuStyle`, `com.caspian.betac.prefs.FlowPreferences`, `betaa/CaspianBridge.java`, `GitHubUpdateManager`, `HostPort`, `.runOnUi`?**
  _High betweenness centrality (0.082) - this node is a cross-community bridge._
- **Should `MainActivity` be split into smaller, more focused modules?**
  _Cohesion score 0.03135483870967742 - nodes in this community are weakly interconnected._
- **Why does `TabController` connect `.addTab` to `MainActivity`, `TabSwitcherController`, `.playUiFeedbackSound`, `TabState`, `KeyValueStore`, `list`, `.restoreOpenTabsState`?**
  _High betweenness centrality (0.030) - this node is a cross-community bridge._
- **Should `browser_control.js` be split into smaller, more focused modules?**
  _Cohesion score 0.05909351692484223 - nodes in this community are weakly interconnected._