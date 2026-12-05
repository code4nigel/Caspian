# Graph Report - Chatgpt Pruner  (2026-12-05)

## Corpus Check
- 149 files · ~349,813 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 303 file(s) not represented in the graph (top: .xml 250, .so 15, .css 11)
- WARNING: 303 of 632 files seen (48%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 3506 nodes · 9356 edges · 332 communities (73 shown, 259 thin omitted)
- Extraction: 90% EXTRACTED · 10% INFERRED · 0% AMBIGUOUS · INFERRED: 919 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `aeec464f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- android.webkit.JavascriptInterface
- MainActivity
- browser_control.js
- .playUiFeedbackSound
- CaspianBridge
- popup.js
- TabController
- MainActivity
- .parseAndDispatch
- android.view.MotionEvent
- android.annotation.SuppressLint
- betac/MainActivity.java
- CaspianDownloadManager
- Override
- org.junit.Test
- scrobby_engine.js
- BrowserPanels
- Override
- rippleframe.js
- Desktop Extension Highlights
- .updateOmniboxState
- .transitionToOrbState
- CaskManager
- MainActivity
- android.webkit.WebView
- android.content.Context
- env
- WaveguardShield
- .setupLiquidGlassYouTubeRemote
- firefox/manifest.json
- CabRadialMenuView
- CaspianBridge
- betac/CaspianBridge.java
- cloud_build_flow.py
- steps
- CaspianDownloadManager.java
- chromium/manifest.json
- TabItem
- .handleMessage
- CaspianBridge
- BrowserChrome
- android.graphics.Canvas
- CaspianMediaService
- BookmarkManager
- .switchToTab
- .getActiveTab
- beta-a/assets/mobile_control.js
- mobile/assets/mobile_control.js
- org.mozilla.geckoview.GeckoSession
- Override
- publish-releases.sh
- TabState
- pdf_viewer.js
- MainActivity
- FloatingBrowserWindow
- speed_content.js
- android.view.View
- BrowserLibrary
- re
- FirefoxBrowserActivity
- content.js
- CaspianWebView
- main/assets/youtube_helper.js
- BrowserActionMenu
- BrowserPreferences
- FirefoxEngine
- chromium/background.js
- firefox/background.js
- android.text.Editable
- stitch-designs/caspian_ai_browser/DESIGN.md
- stitch_caspian_ai_mobile_browser/caspian_ai_browser/DESIGN.md
- stitch_dark_card/DESIGN.md
- stitch_dark_list/DESIGN.md
- Stitch_history_UI/DESIGN.md
- stitch_light_card/DESIGN.md
- stitch_light_list/DESIGN.md
- PodMenu
- RecentsHorizontalScrollView
- .createTabWebView
- SearchEngine
- Override
- pathlib
- WebChromeClient
- android.widget.SeekBar
- main/assets/mobile_pruner.js
- .classify
- com.caspian.betac.security.TrustedHubMessageHandler.HubActionCallback
- AdBlockShield
- Override
- .doUpdateVisitedHistory
- Swipe
- Override
- com.caspian.betac.security.TrustedMediaMessageHandler.MediaMessageCallback
- ChatGPTApiClient
- beta-b/assets/mobile_control.js
- 🌊 Caspian Mobile - Standalone Android Application
- ChatAdapter
- TabControllerDeviceTest.java
- .showHistoryDialog
- generate_amo_assets.py
- Caspian: AI Chat Pruner, Universal Media Speed Engine & Productivity Suite
- browser_downloads.js
- youtube_content.js
- Caspian for Firefox (Mozilla Firefox Browser Extension)
- TabController.TabEventListener
- browser_settings.js
- .evaluateJavascriptInControlSheet
- release_pipeline.py
- .getTabById
- MediaSessionCompat.Callback
- WhisperLib
- beta-a/assets/youtube_helper.js
- beta-b/assets/mobile_pruner.js
- mobile/assets/youtube_helper.js
- 📱 Caspian Android Applications
- beta-a/assets/mobile_pruner.js
- StreamCallback
- mobile/assets/mobile_pruner.js
- Highlights & Features
- 🛡️ Privacy & Security Architecture
- Desktop Extension Installation
- android.text.TextWatcher
- 🌊 Caspian Mobile - Standalone Android Application
- Caspian Domain Glossary
- OnPdfGeneratedCallback
- com.caspian.betac.tabs.TabController.TabEventListener
- TextWatcher
- TextWatcher
- TextWatcher
- .onTouch
- .onTouch
- .onTouch
- .onTouch
- .onTouch
- .onComplete
- .run

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 526 edges
2. `CaspianBridge` - 188 edges
3. `MainActivity` - 116 edges
4. `MainActivity` - 116 edges
5. `CaspianBridge` - 67 edges
6. `CaspianBridge` - 67 edges
7. `TabItem` - 59 edges
8. `MainActivity` - 51 edges
9. `TabController` - 49 edges
10. `BrowserChrome` - 46 edges

## Surprising Connections (you probably didn't know these)
- `TabControllerDeviceTest` --references--> `TabController`  [EXTRACTED]
  caspian-apks/caspian-flow/app/src/androidTest/java/com/caspian/betac/tabs/TabControllerDeviceTest.java → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/tabs/TabController.java
- `MainActivity` --references--> `SearchEngine`  [EXTRACTED]
  caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/MainActivity.java → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/AICommandRouter.java
- `BrowserLibrary` --references--> `BookmarkManager`  [EXTRACTED]
  caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/browser/BrowserLibrary.java → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/BookmarkManager.java
- `CabRadialMenuView` --references--> `BrowserChrome`  [EXTRACTED]
  caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/CabRadialMenuView.java → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/browser/BrowserChrome.java
- `CaspianBridge` --references--> `MainActivity`  [EXTRACTED]
  caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/CaspianBridge.java → caspian-apks/caspian-flow/app/src/main/java/com/caspian/betac/MainActivity.java

## Import Cycles
- None detected.

## Communities (332 total, 259 thin omitted)

### Community 2 - "browser_control.js"
Cohesion: 0.06
Nodes (77): applyCustomBg(), applyCustomGradient(), applyInterfaceDensity(), attachHarborCardListeners(), autoFetchHarborFavicon(), closeControlCasksModal(), closeHarborEditorModal(), closeHarborModal() (+69 more)

### Community 4 - ".playUiFeedbackSound"
Cohesion: 0.09
Nodes (5): View.OnTouchListener, View.OnTouchListener, View.OnTouchListener, View.OnTouchListener, TabGroup

### Community 6 - "popup.js"
Cohesion: 0.05
Nodes (60): accentPicker, applyFontScale(), applyPopupMotion(), applyUiZoom(), DEFAULT_PRESETS, DEFAULTS, DEV_FACTS, dock (+52 more)

### Community 7 - "TabController"
Cohesion: 0.10
Nodes (4): TabController, TabEventListener, TabGroupState, TabControllerTest

### Community 10 - "MainActivity"
Cohesion: 0.07
Nodes (3): MainActivity, WebViewClient, TabItem

### Community 11 - ".parseAndDispatch"
Cohesion: 0.16
Nodes (3): TrustedMediaMessageHandler, MediaMessageCallback, TrustedMediaMessageHandlerTest

### Community 12 - "android.view.MotionEvent"
Cohesion: 0.07
Nodes (3): WhirlpoolOverlayView, AnimatorListenerAdapter, DrawingView

### Community 13 - "android.annotation.SuppressLint"
Cohesion: 0.08
Nodes (5): View.OnTouchListener, OnTouchListener, View.OnTouchListener, ViewTreeObserver.OnGlobalLayoutListener, Runnable

### Community 17 - "CaspianDownloadManager"
Cohesion: 0.09
Nodes (4): CaspianDownloadManager, DownloadItem, DownloadListener, DownloadTask

### Community 18 - "Override"
Cohesion: 0.07
Nodes (7): WebChromeClient, WebChromeClient, WebViewClient, Runnable, WebViewClient, RecognitionListener, android.view.TextureView.SurfaceTextureListener

### Community 20 - "org.junit.Test"
Cohesion: 0.05
Nodes (11): Category, LOCAL_UI, PDF_VIEWER, PUBLIC, TRUSTED_AI, TRUSTED_MEDIA, BrowserChromeTest, BridgeSecurityPolicyTest (+3 more)

### Community 21 - "scrobby_engine.js"
Cohesion: 0.14
Nodes (26): authenticateWithToken(), callLastFm(), cleanTrackInfo(), disconnect(), emitState(), generateSignature(), getRecentScrobbles(), getSettings() (+18 more)

### Community 22 - "BrowserPanels"
Cohesion: 0.08
Nodes (11): BrowserPanels, WebViewClient, Destination, DOWNLOADS, SHEET, GitHubUpdateManager.UpdateCheckCallback, GitHubUpdateManager.DownloadCallback, GitHubUpdateManager (+3 more)

### Community 23 - "Override"
Cohesion: 0.06
Nodes (7): WebChromeClient, Runnable, android.text.TextWatcher, ViewTreeObserver.OnGlobalLayoutListener, RecognitionListener, android.view.TextureView.SurfaceTextureListener, Runnable

### Community 24 - "rippleframe.js"
Cohesion: 0.11
Nodes (43): applyBlurToRegion(), applyCrop(), cancelCropMode(), clearStoredCaptures(), createPdfBlobFromImage(), drawArrow(), fitToScreen(), generatePDF() (+35 more)

### Community 26 - "Desktop Extension Highlights"
Cohesion: 0.25
Nodes (8): 1. RippleFrame: Full-Page Scrolling Screenshot & Annotation Studio, 2. Real-Time AI Chat DOM Pruning, 3. Flow Speed: Universal Media Playback Controller, 4. Universal Transcript Exporter, 4. YouTube Customisation, 5. Temporary Chat Vault, 6. Settings Backup & Migration (JSON Import / Export), Desktop Extension Highlights

### Community 36 - "android.webkit.WebView"
Cohesion: 0.08
Nodes (7): WebChromeClient, WebViewClient, WebViewClient, WebViewClient, WebChromeClient, WebViewClient, WebViewClient

### Community 38 - "env"
Cohesion: 0.05
Nodes (40): default, description, required, type, name, runs-on, steps, ABIS (+32 more)

### Community 41 - "firefox/manifest.json"
Cohesion: 0.06
Nodes (34): action, default_icon, default_popup, background, scripts, browser_specific_settings, gecko, gecko_android (+26 more)

### Community 42 - "CabRadialMenuView"
Cohesion: 0.12
Nodes (5): PodGestures, CabRadialMenuView, AnimatorListenerAdapter, OnRadialActionSelectedListener, ShortcutItem

### Community 45 - "cloud_build_flow.py"
Cohesion: 0.13
Nodes (14): build_adb_install_cmd(), bump_version_code(), _current_branch(), _detect_device_abi(), _dispatch_and_find_run(), main(), parse_abi_choice(), parse_variant() (+6 more)

### Community 46 - "steps"
Cohesion: 0.07
Nodes (29): concurrency, cancel-in-progress, group, CASPIAN_KEY_ALIAS, CASPIAN_KEY_PASSWORD, CASPIAN_KEYSTORE_B64, CASPIAN_KEYSTORE_PASSWORD, GH_TOKEN (+21 more)

### Community 48 - "CaspianDownloadManager.java"
Cohesion: 0.07
Nodes (4): View.OnTouchListener, SearchSuggestionService, SuggestionCallback, SplashActivity

### Community 49 - "chromium/manifest.json"
Cohesion: 0.08
Nodes (26): action, default_icon, default_popup, background, service_worker, commands, reset-colors, toggle-feature (+18 more)

### Community 58 - "android.graphics.Canvas"
Cohesion: 0.13
Nodes (3): SpeechWaveformView, SpeechWaveformView, SpeechWaveformView

### Community 63 - "beta-a/assets/mobile_control.js"
Cohesion: 0.18
Nodes (18): applyCustomBg(), applyCustomGradient(), getSFXFileForType(), handleCreateNewTab(), openGroupOptionsMenu(), openTabOptionsMenu(), playSFX(), renderOpenTabs() (+10 more)

### Community 64 - "mobile/assets/mobile_control.js"
Cohesion: 0.18
Nodes (18): applyCustomBg(), applyCustomGradient(), getSFXFileForType(), handleCreateNewTab(), openGroupOptionsMenu(), openTabOptionsMenu(), playSFX(), renderOpenTabs() (+10 more)

### Community 66 - "org.mozilla.geckoview.GeckoSession"
Cohesion: 0.21
Nodes (3): GeckoSession.ContentDelegate, GeckoSession.NavigationDelegate, GeckoSession.ProgressDelegate

### Community 67 - "Override"
Cohesion: 0.14
Nodes (3): CabRadialMenuView.OnRadialActionSelectedListener, RecognitionListener, BrowserGestures.Listener

### Community 68 - "publish-releases.sh"
Cohesion: 1.00
Nodes (3): publish_flow_release(), run_with_retry(), publish-releases.sh script

### Community 69 - "TabState"
Cohesion: 0.17
Nodes (4): TabState, TabStateRepository, SessionSnapshot, TabStateRepositoryTest

### Community 70 - "pdf_viewer.js"
Cohesion: 0.23
Nodes (20): calculateFitWidthScale(), cancelAllRenderTasks(), clearSearchHighlights(), createPagePlaceholders(), executeSearch(), hideAiMenu(), init(), jumpToPage() (+12 more)

### Community 73 - "FloatingBrowserWindow"
Cohesion: 0.20
Nodes (4): BrowserChoiceWindow, FloatingBrowserWindow, View.OnTouchListener, FrameLayout

### Community 74 - "speed_content.js"
Cohesion: 0.25
Nodes (18): applySpeedToAllMedia(), clearSpeedHud(), cycleToNextSpeed(), enforceRate(), findAllMediaElements(), injectHudStyles(), isEditingText(), loadConfig() (+10 more)

### Community 76 - "android.view.View"
Cohesion: 0.21
Nodes (4): CaspianPhysics, View.OnTouchListener, View.OnTouchListener, View.OnTouchListener

### Community 78 - "re"
Cohesion: 0.27
Nodes (4): update_html(), bump_gradle_version(), main(), run_cmd()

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

### Community 89 - "android.text.Editable"
Cohesion: 0.14
Nodes (3): TextWatcher, TextWatcher, TextWatcher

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

### Community 102 - "SearchEngine"
Cohesion: 0.23
Nodes (7): AICommandRouter, RouteResult, SearchEngine, BING, BRAVE, DUCKDUCKGO, GOOGLE

### Community 108 - "main/assets/mobile_pruner.js"
Cohesion: 0.35
Nodes (9): applyPruningDirect(), clearAllPruning(), ensurePrunerStyles(), findVisibleCenterTurnIndex(), getTopLevelTurns(), initObserver(), loadState(), onScrollHandler() (+1 more)

### Community 109 - ".classify"
Cohesion: 0.24
Nodes (3): ScrollView, View.OnTouchListener, BrowserGesturesTest

### Community 114 - "Override"
Cohesion: 0.20
Nodes (3): WebViewClient, WebViewClient, ViewTreeObserver.OnGlobalLayoutListener

### Community 116 - "Swipe"
Cohesion: 0.22
Nodes (7): Listener, Swipe, DOWN, LEFT, NONE, RIGHT, UP

### Community 119 - "ChatGPTApiClient"
Cohesion: 0.36
Nodes (3): ChatGPTApiClient, ModelItem, ModelsCallback

### Community 120 - "beta-b/assets/mobile_control.js"
Cohesion: 0.33
Nodes (6): renderOpenTabs(), restoreSavedSettings(), setTheme(), syncAppVersion(), syncHostPageTheme(), updateDebugRecUI()

### Community 121 - "🌊 Caspian Mobile - Standalone Android Application"
Cohesion: 0.22
Nodes (8): Build Command, 🛠️ Building From Source, 🌊 Caspian Mobile - Standalone Android Application, 🎨 Design Fusion System, 📱 Key Features, Prerequisites, 🔒 Privacy Guarantee, 📁 Repository Structure

### Community 122 - "ChatAdapter"
Cohesion: 0.19
Nodes (3): ChatAdapter, ChatViewHolder, ChatMessage

### Community 125 - "generate_amo_assets.py"
Cohesion: 0.29
Nodes (5): create_caspian_flow_icon(), create_round_icon(), backdrop(), main(), place()

### Community 127 - "Caspian: AI Chat Pruner, Universal Media Speed Engine & Productivity Suite"
Cohesion: 0.22
Nodes (9): 📱 Android Platforms, Caspian: AI Chat Pruner, Universal Media Speed Engine & Productivity Suite, Caspian Flow Mobile Interface Showcase, Caspian v6.4.7 screenshots, 🖥️ Desktop Platforms, License, 🦊 Official Firefox Add-on (Now Live!), Platforms & Ecosystem (+1 more)

### Community 131 - "browser_downloads.js"
Cohesion: 0.50
Nodes (7): formatDownloadBytes(), getFileCategoryInfo(), initDownloadManagerUI(), refreshDownloadsList(), renderDownloadsUI(), switchDownloadsTab(), updateDownloadsBadge()

### Community 132 - "youtube_content.js"
Cohesion: 0.50
Nodes (6): applyYouTubeOptimizations(), injectStyles(), queueApply(), refreshEngineState(), startEngine(), stopEngine()

### Community 134 - "Caspian for Firefox (Mozilla Firefox Browser Extension)"
Cohesion: 0.25
Nodes (6): Caspian for Firefox (Mozilla Firefox Browser Extension), How to Install in Firefox, Option 1: Official Mozilla Add-ons Store (Recommended), Option 2: Load as Temporary Add-on (Development & Immediate Testing), Package and update the Firefox listing, Technical Porting Specifications (Firefox MV3)

### Community 136 - "browser_settings.js"
Cohesion: 0.38
Nodes (4): filterSettings(), matchesTerms(), refreshPreferences(), updateAppearanceMode()

### Community 138 - "release_pipeline.py"
Cohesion: 0.19
Nodes (8): main(), _collect_extension_files(), load_products(), main(), package_extensions(), parse_gradle_version(), stage_apk(), ReleasePipelineTests

### Community 157 - "beta-b/assets/mobile_pruner.js"
Cohesion: 0.52
Nodes (6): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), queryShadowSelectorAll(), startObserver()

### Community 159 - "📱 Caspian Android Applications"
Cohesion: 0.29
Nodes (7): APK Installation & Setup, 📱 Caspian Android Applications, 🔄 How to Keep Caspian Android Updated, Key Mobile Capabilities, Method 1: Built-in In-App Auto-Updater (Zero Configuration), Method 2: Centralized Background Updates via Obtainium, What is Caspian for Android?

### Community 162 - "beta-a/assets/mobile_pruner.js"
Cohesion: 0.60
Nodes (5): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), startObserver()

### Community 164 - "mobile/assets/mobile_pruner.js"
Cohesion: 0.60
Nodes (5): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), startObserver()

### Community 166 - "Highlights & Features"
Cohesion: 0.33
Nodes (6): 1. Real-Time AI Chat DOM Pruning, 2. Temporary Chat Vault & Session Converter, 3. Flow Speed: Universal Media Playback Controller, 4. YouTube Customisation, 5. RippleFrame: Full-Page Screenshot & Annotation Studio, Highlights & Features

### Community 167 - "🛡️ Privacy & Security Architecture"
Cohesion: 0.33
Nodes (6): 1. 100% Local Execution, 2. Why Caspian Does What It Does, 3. Zero Telemetry & Zero Data Collection, 4. Permission Transparency, 5. Auditable Open-Source Code, 🛡️ Privacy & Security Architecture

### Community 168 - "Desktop Extension Installation"
Cohesion: 0.33
Nodes (6): Desktop Extension Installation, 🌐 For Chromium Browsers (Chrome, Edge, Brave, Arc, etc.), 🦊 For Mozilla Firefox, Method 1: Official Firefox Add-ons Store (AMO) — Recommended, Method 2: GitHub Release Archive / Developer Sideload (`about:debugging`), Supported Browsers

### Community 174 - "🌊 Caspian Mobile - Standalone Android Application"
Cohesion: 0.40
Nodes (4): 🌊 Caspian Mobile - Standalone Android Application, 🎨 Design Fusion System, 📱 Features, 📁 Repository Structure (Decoupled Android App)

### Community 177 - "Caspian Domain Glossary"
Cohesion: 0.40
Nodes (4): Architectural Terms, Caspian Domain Glossary, Product & Territory Map, Supporting Zones

## Knowledge Gaps
- **17 isolated node(s):** `RFC-1321`, `GOOGLE`, `DUCKDUCKGO`, `BRAVE`, `BING` (+12 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 657 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **259 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MainActivity` connect `MainActivity` to `BrowserLibrary.java`, `android.webkit.JavascriptInterface`, `android.net.Uri`, `.syncTimelineBarWidth`, `.playUiFeedbackSound`, `TabController`, `betaa/MainActivity.java`, `.evaluateJavascriptInControlSheet`, `.getTabById`, `android.view.MotionEvent`, `android.annotation.SuppressLint`, `betac/MainActivity.java`, `CaspianDownloadManager`, `BrowserPanels`, `.updateOmniboxState`, `.transitionToOrbState`, `CaskManager`, `.browserPreferences`, `.updateMediaMetadata`, `android.webkit.WebView`, `WaveguardShield`, `.setupLiquidGlassYouTubeRemote`, `CabRadialMenuView`, `CaspianDownloadManager.java`, `TabItem`, `.getWaveguardShield`, `.savePref`, `.getTabs`, `BrowserChrome`, `.saveSetting`, `.setThemeMode`, `android.graphics.Canvas`, `.switchToTab`, `.getActionButtonClicks`, `.getInterfaceDensity`, `.getOmniboxMenuStyle`, `.getOmniboxPosition`, `.getOmniboxScrollMode`, `.getPodSettingsJson`, `.getTabSwitcherViewStyle`, `.getThemeAccentColor`, `.getThemeSecondaryColor`, `.isDebugRecording`, `.isTabStripEnabled`, `Override`, `.setChatgptDockAutoCollapse`, `.setGeminiDockAutoCollapse`, `android.view.View`, `BrowserLibrary`, `.setGoogleDockAutoCollapse`, `.setInterfaceDensity`, `.setOmniboxMenuStyle`, `CaspianWebView`, `.applySplitViewLayout`, `.setSfxVolume`, `BrowserActionMenu`, `BrowserPreferences`, `.setTabStripEnabled`, `.setYtRemoteAutoCollapse`, `PodMenu`, `.applyPodCustomization`, `RecentsHorizontalScrollView`, `android.content.Intent`, `SearchEngine`, `WebChromeClient`, `android.widget.SeekBar`, `.switchCaspianCask`, `com.caspian.betac.security.TrustedHubMessageHandler.HubActionCallback`, `com.caspian.betac.security.TrustedMediaMessageHandler.MediaMessageCallback`, `.showHistoryDialog`?**
  _High betweenness centrality (0.192) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `CaspianBridge` (e.g. with `.setupControlSheet()` and `.setupLiquidGlassChatGPTDock()`) actually correct?**
  _`CaspianBridge` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `RFC-1321`, `GOOGLE`, `DUCKDUCKGO` to the rest of the system?**
  _17 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `android.webkit.JavascriptInterface` be split into smaller, more focused modules?**
  _Cohesion score 0.03772931810314988 - nodes in this community are weakly interconnected._
- **Why does `CaspianBridge` connect `android.webkit.JavascriptInterface` to `MainActivity`, `BrowserPanels`, `.updateOmniboxState`, `.browserPreferences`, `.updateMediaMetadata`, `WaveguardShield`, `betac/CaspianBridge.java`, `.getWaveguardShield`, `.savePref`, `.saveSetting`, `.setThemeMode`, `.getActionButtonClicks`, `.getInterfaceDensity`, `.getOmniboxMenuStyle`, `.getOmniboxPosition`, `.getOmniboxScrollMode`, `.getPodSettingsJson`, `.getTabSwitcherViewStyle`, `.getThemeAccentColor`, `.getThemeSecondaryColor`, `.isDebugRecording`, `.isTabStripEnabled`, `.setChatgptDockAutoCollapse`, `.setGeminiDockAutoCollapse`, `.getInstance`, `.setGoogleDockAutoCollapse`, `.setInterfaceDensity`, `.setOmniboxMenuStyle`, `.setSfxVolume`, `.setTabStripEnabled`, `.setYtRemoteAutoCollapse`, `.applyPodCustomization`, `.switchCaspianCask`?**
  _High betweenness centrality (0.048) - this node is a cross-community bridge._
- **Should `MainActivity` be split into smaller, more focused modules?**
  _Cohesion score 0.03797979797979798 - nodes in this community are weakly interconnected._
- **Why does `MainActivity` connect `MainActivity` to `BrowserLibrary.java`, `android.net.Uri`, `android.webkit.WebView`, `android.content.Intent`, `CaspianBridge`, `betaa/MainActivity.java`, `.saveTabsToPrefs`, `android.view.View`, `CaspianDownloadManager.java`, `.doUpdateVisitedHistory`, `Override`, `android.graphics.Canvas`?**
  _High betweenness centrality (0.036) - this node is a cross-community bridge._