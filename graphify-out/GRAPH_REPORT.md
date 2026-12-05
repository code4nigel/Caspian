# Graph Report - Chatgpt Pruner  (2026-11-19)

## Corpus Check
- 150 files · ~667,802 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 2762 nodes · 6970 edges · 156 communities (79 shown, 36 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 506 edges (avg confidence: 0.81)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `0ecca20b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- android.webkit.JavascriptInterface
- MainActivity
- browser_control.js
- .onCreate
- Caspian/popup.js
- .restoreLastClosedBatch
- CaspianBridge
- CaspianBridge
- CaspianDownloadManager
- betac/MainActivity.java
- rippleframe.js
- .parseAndDispatch
- WhirlpoolOverlayView
- MainActivity
- MainActivity
- MainActivity
- android.graphics.Bitmap
- CaskManager
- caspian fox extension/popup.js
- .getTabById
- org.junit.Test
- scrobby_engine.js
- CaspianBridge
- Caspian-Android/assets/mobile_control.js
- Caspian-Beta-A/assets/mobile_control.js
- BrowserPanels
- Caspian: AI Chat Pruner, Universal Media Speed Engine & Productivity Suite
- .getYouTubeTab
- pdf_viewer.js
- FirefoxBrowserActivity
- RecentsHorizontalScrollView
- .isAuthorized
- .switchTab
- .switchTab
- .dpToPx
- WaveguardShield
- FirefoxEngine
- content.js
- .showCardGridEditDialog
- stitch_designs/caspian_ai_browser/DESIGN.md
- stitch_caspian_ai_mobile_browser/caspian_ai_browser/DESIGN.md
- stitch_dark_card/DESIGN.md
- stitch_dark_list/DESIGN.md
- Stitch_history_UI/DESIGN.md
- stitch_light_card/DESIGN.md
- stitch_light_list/DESIGN.md
- AdBlockShield
- android.os.Handler
- .resolve
- caspian fox extension/rippleframe.js
- TabController
- .setupFloatingYouTubeRemote
- .getInstance
- Caspian/speed_content.js
- main/assets/mobile_pruner.js
- .onCreate
- .onBackPressed
- android.content.Context
- CaspianMediaService
- main/assets/youtube_helper.js
- caspian fox extension/manifest.json
- 🌊 Caspian Mobile - Standalone Android Application
- Caspian-Beta-B/assets/mobile_control.js
- CaspianPdfExporter.java
- WhisperLib
- publish-releases.sh
- Caspian-Android/assets/youtube_helper.js
- background.js
- TabState
- SwipeableViewFlipper
- Caspian-Beta-A/assets/youtube_helper.js
- Caspian-Beta-B/assets/mobile_pruner.js
- Caspian-Android/assets/mobile_pruner.js
- android.view.View
- Caspian-Beta-A/assets/mobile_pruner.js
- bump_and_release.py
- betaC/gradlew
- Caspian-Android/gradlew
- Caspian-Beta-A/gradlew
- 🌊 Caspian Mobile - Standalone Android Application
- Caspian-Beta-B/gradlew
- applyYouTubeOptimizations
- manifest.json
- ChatAdapter
- TabControllerDeviceTest
- BookmarkManager
- generate_amo_assets.py
- BrowserChrome
- caspian fox extension/content.js
- .playUiFeedbackSound
- android.net.Uri
- BrowserPreferences
- Highlights & Features
- caspian fox extension/speed_content.js
- CabRadialMenuView
- caspian fox extension/background.js
- applyYouTubeOptimizations
- Swipe
- package_extensions.py
- .showCaspianCustomPopup
- browser_downloads.js
- .addressBar
- FileOutputStream
- browser_settings.js
- .close
- android.media.MediaPlayer
- android.view.TextureView
- Canvas
- Paint
- AudioRecord
- CustomViewCallback
- HorizontalScrollView
- SpeechWaveformView
- WakeLock
- ScrollView

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 498 edges
2. `CaspianBridge` - 182 edges
3. `MainActivity` - 114 edges
4. `MainActivity` - 114 edges
5. `TabItem` - 54 edges
6. `CaspianBridge` - 52 edges
7. `CaspianBridge` - 52 edges
8. `MainActivity` - 51 edges
9. `TabController` - 45 edges
10. `CaspianDownloadManager` - 38 edges

## Surprising Connections (you probably didn't know these)
- `CabRadialMenuView` --references--> `BrowserChrome`  [EXTRACTED]
  betaC/app/src/main/java/com/caspian/betac/CabRadialMenuView.java → betaC/app/src/main/java/com/caspian/betac/browser/BrowserChrome.java
- `CaspianBridge` --references--> `MainActivity`  [EXTRACTED]
  betaC/app/src/main/java/com/caspian/betac/CaspianBridge.java → betaC/app/src/main/java/com/caspian/betac/MainActivity.java
- `MainActivity` --references--> `CaspianWebView`  [EXTRACTED]
  betaC/app/src/main/java/com/caspian/betac/MainActivity.java → betaC/app/src/main/java/com/caspian/betac/CaspianWebView.java
- `BrowserLibrary` --references--> `MainActivity`  [EXTRACTED]
  betaC/app/src/main/java/com/caspian/betac/browser/BrowserLibrary.java → betaC/app/src/main/java/com/caspian/betac/MainActivity.java
- `MainActivity` --references--> `BrowserPanels`  [EXTRACTED]
  betaC/app/src/main/java/com/caspian/betac/MainActivity.java → betaC/app/src/main/java/com/caspian/betac/browser/BrowserPanels.java

## Import Cycles
- None detected.

## Communities (156 total, 36 thin omitted)

### Community 1 - "MainActivity"
Cohesion: 0.02
Nodes (17): AudioRecord, Intent, LruCache, SearchEngine, WebView, MainActivity, MultiTabDragState, BookmarkManager (+9 more)

### Community 2 - "browser_control.js"
Cohesion: 0.06
Nodes (77): applyCustomBg(), applyCustomGradient(), applyInterfaceDensity(), attachHarborCardListeners(), autoFetchHarborFavicon(), closeControlCasksModal(), closeHarborEditorModal(), closeHarborModal() (+69 more)

### Community 3 - ".onCreate"
Cohesion: 0.08
Nodes (3): android.content.res.Configuration, Override, BroadcastReceiver

### Community 4 - "Caspian/popup.js"
Cohesion: 0.06
Nodes (54): accentPicker, applyFontScale(), applyUiZoom(), DEFAULT_PRESETS, DEFAULTS, DEV_FACTS, escapeHtml(), exportGoogleDocFile() (+46 more)

### Community 8 - "CaspianDownloadManager"
Cohesion: 0.11
Nodes (7): android.app.NotificationManager, CaspianDownloadManager, DownloadItem, DownloadListener, DownloadTask, Handler, Override

### Community 9 - "betac/MainActivity.java"
Cohesion: 0.08
Nodes (34): android.content.BroadcastReceiver, android.content.Intent, android.graphics.drawable.GradientDrawable, android.media.AudioRecord, android.media.SoundPool, android.os.Bundle, android.speech.SpeechRecognizer, android.support.v4.media.session.MediaSessionCompat (+26 more)

### Community 10 - "rippleframe.js"
Cohesion: 0.13
Nodes (40): applyBlurToRegion(), applyCrop(), cancelCropMode(), clearStoredCaptures(), createPdfBlobFromImage(), drawArrow(), fitToScreen(), generatePDF() (+32 more)

### Community 11 - ".parseAndDispatch"
Cohesion: 0.18
Nodes (4): MediaMessageCallback, TrustedMediaMessageHandler, TrustedMediaMessageHandlerTest, WebMessageListener

### Community 12 - "WhirlpoolOverlayView"
Cohesion: 0.13
Nodes (14): android.graphics.PointF, android.graphics.Rect, android.widget.Button, android.widget.HorizontalScrollView, android.widget.LinearLayout, DrawingView, Button, HorizontalScrollView (+6 more)

### Community 13 - "MainActivity"
Cohesion: 0.08
Nodes (7): android.annotation.SuppressLint, androidx.drawerlayout.widget.DrawerLayout, ChatMessage, Intent, Override, WebView, MainActivity

### Community 14 - "MainActivity"
Cohesion: 0.09
Nodes (6): AudioRecord, Intent, MediaPlayer, PermissionRequest, TextureView, MainActivity

### Community 15 - "MainActivity"
Cohesion: 0.05
Nodes (11): AudioRecord, CustomViewCallback, FrameLayout, Intent, MediaPlayer, Override, PermissionRequest, SoundPool (+3 more)

### Community 16 - "android.graphics.Bitmap"
Cohesion: 0.13
Nodes (5): android.graphics.Bitmap, Handler, Canvas, WeakReference, WhirlpoolOverlayView

### Community 17 - "CaskManager"
Cohesion: 0.08
Nodes (10): CaskItem, CaskManager, JSONObject, WebView, JSONObject, CaspianWebView, Override, OnLinkLongPressListener (+2 more)

### Community 18 - "caspian fox extension/popup.js"
Cohesion: 0.06
Nodes (54): accentPicker, applyFontScale(), applyUiZoom(), DEFAULT_PRESETS, DEFAULTS, DEV_FACTS, escapeHtml(), exportGoogleDocFile() (+46 more)

### Community 20 - "org.junit.Test"
Cohesion: 0.08
Nodes (6): HubActionCallback, TrustedHubMessageHandler, TrustedHubMessageHandlerTest, WebViewSecurityPolicyTest, java.util.regex.Pattern, org.junit.Test

### Community 21 - "scrobby_engine.js"
Cohesion: 0.14
Nodes (26): authenticateWithToken(), callLastFm(), cleanTrackInfo(), disconnect(), emitState(), generateSignature(), getRecentScrobbles(), getSettings() (+18 more)

### Community 23 - "Caspian-Android/assets/mobile_control.js"
Cohesion: 0.19
Nodes (18): applyCustomBg(), applyCustomGradient(), getSFXFileForType(), handleCreateNewTab(), openGroupOptionsMenu(), openTabOptionsMenu(), playSFX(), renderOpenTabs() (+10 more)

### Community 24 - "Caspian-Beta-A/assets/mobile_control.js"
Cohesion: 0.19
Nodes (18): applyCustomBg(), applyCustomGradient(), getSFXFileForType(), handleCreateNewTab(), openGroupOptionsMenu(), openTabOptionsMenu(), playSFX(), renderOpenTabs() (+10 more)

### Community 25 - "BrowserPanels"
Cohesion: 0.10
Nodes (11): BrowserPanels, Destination, DOWNLOADS, SETTINGS, SHEET, DownloadCallback, GitHubUpdateManager, JSONObject (+3 more)

### Community 26 - "Caspian: AI Chat Pruner, Universal Media Speed Engine & Productivity Suite"
Cohesion: 0.07
Nodes (28): 1-Click Setup with Configuration File, 1. RippleFrame: Full-Page Scrolling Screenshot & Annotation Studio, 2. Real-Time AI Chat DOM Pruning, 3. Flow Speed: Universal Media Playback Controller, 4. Universal Transcript Exporter, 4. YouTube Home Feed Cleaner & Instant Feedback, 5. Temporary Chat Vault, 6. Settings Backup & Migration (JSON Import / Export) (+20 more)

### Community 28 - "pdf_viewer.js"
Cohesion: 0.23
Nodes (20): calculateFitWidthScale(), cancelAllRenderTasks(), clearSearchHighlights(), createPagePlaceholders(), executeSearch(), hideAiMenu(), init(), jumpToPage() (+12 more)

### Community 30 - "FirefoxBrowserActivity"
Cohesion: 0.23
Nodes (4): FirefoxBrowserActivity, Button, ImageButton, Override

### Community 31 - "RecentsHorizontalScrollView"
Cohesion: 0.28
Nodes (3): android.animation.ValueAnimator, Override, RecentsHorizontalScrollView

### Community 32 - ".isAuthorized"
Cohesion: 0.09
Nodes (10): BridgeSecurityPolicy, Category, LOCAL_UI, PDF_VIEWER, PUBLIC, TRUSTED_AI, TRUSTED_MEDIA, OriginVerifier (+2 more)

### Community 36 - "WaveguardShield"
Cohesion: 0.09
Nodes (5): android.webkit.WebResourceResponse, JSONObject, WebResourceResponse, OnUpdateListener, WaveguardShield

### Community 37 - "FirefoxEngine"
Cohesion: 0.24
Nodes (6): FirefoxEngine, Tab, GeckoSession, org.mozilla.geckoview.GeckoRuntime, org.mozilla.geckoview.GeckoSession, org.mozilla.geckoview.GeckoView

### Community 38 - "content.js"
Cohesion: 0.25
Nodes (11): applyTurbo(), checkAndRestoreTransferContext(), clearAllPruning(), domObserver, extractConversationData(), getChatTitle(), getTopLevelTurns(), isSiteDisabled() (+3 more)

### Community 40 - "stitch_designs/caspian_ai_browser/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 41 - "stitch_caspian_ai_mobile_browser/caspian_ai_browser/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 42 - "stitch_dark_card/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 43 - "stitch_dark_list/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 44 - "Stitch_history_UI/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 45 - "stitch_light_card/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 46 - "stitch_light_list/DESIGN.md"
Cohesion: 0.14
Nodes (13): Action Pods, Badges & Chips, Brand & Style, Cards, Colors, Components, Elevation & Depth, Input Fields (+5 more)

### Community 48 - "android.os.Handler"
Cohesion: 0.12
Nodes (12): android.app.Activity, android.os.Handler, SearchSuggestionService, SuggestionCallback, ChatGPTApiClient, Handler, ModelItem, ModelsCallback (+4 more)

### Community 49 - ".resolve"
Cohesion: 0.22
Nodes (7): AICommandRouter, RouteResult, SearchEngine, BING, BRAVE, DUCKDUCKGO, GOOGLE

### Community 50 - "caspian fox extension/rippleframe.js"
Cohesion: 0.13
Nodes (40): applyBlurToRegion(), applyCrop(), cancelCropMode(), clearStoredCaptures(), createPdfBlobFromImage(), drawArrow(), fitToScreen(), generatePDF() (+32 more)

### Community 51 - "TabController"
Cohesion: 0.10
Nodes (4): TabController, TabEventListener, TabGroupState, TabControllerTest

### Community 54 - "Caspian/speed_content.js"
Cohesion: 0.26
Nodes (12): applySpeedToAllMedia(), cycleToNextSpeed(), enforceRate(), findAllMediaElements(), injectHudStyles(), loadConfig(), observeRoot(), parseCycleList() (+4 more)

### Community 55 - "main/assets/mobile_pruner.js"
Cohesion: 0.35
Nodes (9): applyPruningDirect(), clearAllPruning(), ensurePrunerStyles(), findVisibleCenterTurnIndex(), getTopLevelTurns(), initObserver(), loadState(), onScrollHandler() (+1 more)

### Community 58 - "android.content.Context"
Cohesion: 0.08
Nodes (16): android.content.Context, android.graphics.Canvas, android.graphics.Paint, android.util.AttributeSet, android.util.LruCache, Intent, Override, Override (+8 more)

### Community 59 - "CaspianMediaService"
Cohesion: 0.15
Nodes (11): android.app.Notification, android.app.Service, android.os.IBinder, CaspianMediaService, Handler, Intent, Override, WakeLock (+3 more)

### Community 60 - "main/assets/youtube_helper.js"
Cohesion: 0.19
Nodes (10): attachVideoListeners(), cleanYouTubeData(), dispatchScrobbyState(), executeFastForwardSkip(), handleSettingsInteraction(), postCaspianMediaMessage(), reparentFsMenus(), scheduleAdFallbackTick() (+2 more)

### Community 62 - "caspian fox extension/manifest.json"
Cohesion: 0.06
Nodes (35): action, default_icon, default_popup, background, scripts, browser_specific_settings, gecko, gecko_android (+27 more)

### Community 63 - "🌊 Caspian Mobile - Standalone Android Application"
Cohesion: 0.22
Nodes (8): Build Command, 🛠️ Building From Source, 🌊 Caspian Mobile - Standalone Android Application, 🎨 Design Fusion System, 📱 Key Features, Prerequisites, 🔒 Privacy Guarantee, 📁 Repository Structure

### Community 64 - "Caspian-Beta-B/assets/mobile_control.js"
Cohesion: 0.33
Nodes (6): renderOpenTabs(), restoreSavedSettings(), setTheme(), syncAppVersion(), syncHostPageTheme(), updateDebugRecUI()

### Community 65 - "CaspianPdfExporter.java"
Cohesion: 0.15
Nodes (10): android.graphics.pdf.PdfDocument, android.graphics.RectF, android.text.StaticLayout, android.text.TextPaint, CaspianPdfExporter, FormattedBlock, OnPdfGeneratedCallback, PdfDocument (+2 more)

### Community 68 - "publish-releases.sh"
Cohesion: 1.00
Nodes (3): publish_flow_release(), run_with_retry(), publish-releases.sh script

### Community 70 - "background.js"
Cohesion: 0.43
Nodes (5): captureTabWithQuotaRetry(), performRippleFrameCapture(), saveCaptureToDB(), studioTabIds, updateSpeedBadge()

### Community 71 - "TabState"
Cohesion: 0.16
Nodes (5): android.content.SharedPreferences, TabState, SessionSnapshot, TabStateRepository, TabStateRepositoryTest

### Community 72 - "SwipeableViewFlipper"
Cohesion: 0.27
Nodes (4): android.widget.ViewFlipper, Override, OnPageChangeListener, SwipeableViewFlipper

### Community 74 - "Caspian-Beta-B/assets/mobile_pruner.js"
Cohesion: 0.52
Nodes (6): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), queryShadowSelectorAll(), startObserver()

### Community 75 - "Caspian-Android/assets/mobile_pruner.js"
Cohesion: 0.60
Nodes (5): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), startObserver()

### Community 76 - "android.view.View"
Cohesion: 0.21
Nodes (6): android.view.View, androidx.dynamicanimation.animation.SpringAnimation, CaspianPhysics, SpringAnimation, ViewProperty, WeakHashMap

### Community 77 - "Caspian-Beta-A/assets/mobile_pruner.js"
Cohesion: 0.60
Nodes (5): applyPruning(), debouncedApplyPruning(), getTopLevelTurns(), loadState(), startObserver()

### Community 78 - "bump_and_release.py"
Cohesion: 0.83
Nodes (3): bump_gradle_version(), main(), run_cmd()

### Community 80 - "betaC/gradlew"
Cohesion: 0.70
Nodes (4): gradlew script, die(), save(), warn()

### Community 81 - "Caspian-Android/gradlew"
Cohesion: 0.70
Nodes (4): gradlew script, die(), save(), warn()

### Community 82 - "Caspian-Beta-A/gradlew"
Cohesion: 0.70
Nodes (4): gradlew script, die(), save(), warn()

### Community 83 - "🌊 Caspian Mobile - Standalone Android Application"
Cohesion: 0.40
Nodes (4): 🌊 Caspian Mobile - Standalone Android Application, 🎨 Design Fusion System, 📱 Features, 📁 Repository Structure (Decoupled Android App)

### Community 84 - "Caspian-Beta-B/gradlew"
Cohesion: 0.70
Nodes (4): gradlew script, die(), save(), warn()

### Community 121 - "manifest.json"
Cohesion: 0.07
Nodes (27): action, default_icon, default_popup, background, service_worker, commands, reset-colors, toggle-feature (+19 more)

### Community 122 - "ChatAdapter"
Cohesion: 0.20
Nodes (8): Adapter, androidx.annotation.NonNull, androidx.recyclerview.widget.RecyclerView, ChatAdapter, ChatViewHolder, Override, io.noties.markwon.Markwon, ViewHolder

### Community 123 - "TabControllerDeviceTest"
Cohesion: 0.24
Nodes (4): androidx.test.ext.junit.runners.AndroidJUnit4, TabControllerDeviceTest, org.junit.Before, org.junit.runner.RunWith

### Community 124 - "BookmarkManager"
Cohesion: 0.07
Nodes (12): android.database.sqlite.SQLiteDatabase, android.database.sqlite.SQLiteOpenHelper, BookmarkItem, BookmarkManager, JSONObject, BrowserLibrary, LinearLayout, HistoryEntry (+4 more)

### Community 125 - "generate_amo_assets.py"
Cohesion: 0.70
Nodes (4): create_gradient_canvas(), draw_pill(), draw_rounded_shadow_card(), render_slide()

### Community 126 - "BrowserChrome"
Cohesion: 0.19
Nodes (3): BrowserChrome, LinearLayout, PodMenu

### Community 127 - "caspian fox extension/content.js"
Cohesion: 0.25
Nodes (11): applyTurbo(), checkAndRestoreTransferContext(), clearAllPruning(), domObserver, extractConversationData(), getChatTitle(), getTopLevelTurns(), isSiteDisabled() (+3 more)

### Community 128 - ".playUiFeedbackSound"
Cohesion: 0.16
Nodes (12): Button, FrameLayout, ImageButton, LinearLayout, ScrollView, TextView, TabGroup, TabItem (+4 more)

### Community 129 - "android.net.Uri"
Cohesion: 0.22
Nodes (5): android.net.Uri, androidx.webkit.JavaScriptReplyProxy, androidx.webkit.WebMessageCompat, Override, Override

### Community 131 - "Highlights & Features"
Cohesion: 0.15
Nodes (12): 1. Real-Time AI Chat DOM Pruning, 2. Temporary Chat Vault & Session Converter, 3. Flow Speed: Universal Media Playback Controller, 4. YouTube Home Feed Cleaner & Instant Feedback, 5. RippleFrame: Full-Page Screenshot & Annotation Studio, Caspian for Firefox (Mozilla Firefox Browser Extension), Highlights & Features, How to Install in Firefox (+4 more)

### Community 132 - "caspian fox extension/speed_content.js"
Cohesion: 0.26
Nodes (12): applySpeedToAllMedia(), cycleToNextSpeed(), enforceRate(), findAllMediaElements(), injectHudStyles(), loadConfig(), observeRoot(), parseCycleList() (+4 more)

### Community 133 - "CabRadialMenuView"
Cohesion: 0.13
Nodes (7): Override, PodGestures, CabRadialMenuView, OnRadialActionSelectedListener, ShortcutItem, OnTouchListener, Paint

### Community 134 - "caspian fox extension/background.js"
Cohesion: 0.43
Nodes (5): captureTabWithQuotaRetry(), performRippleFrameCapture(), saveCaptureToDB(), studioTabIds, updateSpeedBadge()

### Community 137 - "Swipe"
Cohesion: 0.22
Nodes (7): Swipe, DOWN, LEFT, NONE, RIGHT, UP, BrowserGesturesTest

### Community 138 - "package_extensions.py"
Cohesion: 0.53
Nodes (5): get_manifest_version(), main(), package_extension(), package_extensions.py Utility script to package Caspian Chromium and Firefox…, zip_folder()

### Community 139 - ".showCaspianCustomPopup"
Cohesion: 0.22
Nodes (3): CaspianMenuItem, DoubleConsumer, PopupWindow

### Community 140 - "browser_downloads.js"
Cohesion: 0.50
Nodes (7): formatDownloadBytes(), getFileCategoryInfo(), initDownloadManagerUI(), refreshDownloadsList(), renderDownloadsUI(), switchDownloadsTab(), updateDownloadsBadge()

## Knowledge Gaps
- **210 isolated node(s):** `UP`, `DOWN`, `LEFT`, `RIGHT`, `NONE` (+205 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 519 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **36 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MainActivity` connect `MainActivity` to `android.webkit.JavascriptInterface`, `android.net.Uri`, `BrowserPreferences`, `.playUiFeedbackSound`, `.onCreate`, `CabRadialMenuView`, `.restoreLastClosedBatch`, `CaspianDownloadManager`, `betac/MainActivity.java`, `.showCaspianCustomPopup`, `WhirlpoolOverlayView`, `.addressBar`, `android.graphics.Bitmap`, `CaskManager`, `.getTabById`, `BrowserPanels`, `.getYouTubeTab`, `RecentsHorizontalScrollView`, `.dpToPx`, `WaveguardShield`, `.showCardGridEditDialog`, `android.os.Handler`, `TabController`, `android.content.Context`, `.addNewTab`, `android.view.View`, `BookmarkManager`, `BrowserChrome`?**
  _High betweenness centrality (0.225) - this node is a cross-community bridge._
- **Why does `CaspianBridge` connect `android.webkit.JavascriptInterface` to `MainActivity`, `WaveguardShield`, `betac/MainActivity.java`, `FileOutputStream`, `CaskManager`, `.getInstance`, `BrowserPanels`, `.switchCaspianCask`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Why does `MainActivity` connect `MainActivity` to `android.net.Uri`, `.switchTab`, `CaspianBridge`, `betac/MainActivity.java`, `android.view.View`, `android.os.Handler`, `.setupFloatingYouTubeRemote`, `.onCreate`, `.onBackPressed`, `android.content.Context`, `.getActiveTab`?**
  _High betweenness centrality (0.045) - this node is a cross-community bridge._
- **What connects `UP`, `DOWN`, `LEFT` to the rest of the system?**
  _210 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `android.webkit.JavascriptInterface` be split into smaller, more focused modules?**
  _Cohesion score 0.026309174696271472 - nodes in this community are weakly interconnected._
- **Should `MainActivity` be split into smaller, more focused modules?**
  _Cohesion score 0.023996221067548416 - nodes in this community are weakly interconnected._
- **Should `browser_control.js` be split into smaller, more focused modules?**
  _Cohesion score 0.05938037865748709 - nodes in this community are weakly interconnected._