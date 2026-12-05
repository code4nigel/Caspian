package com.caspian.betac.bridge;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.util.Base64;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.caspian.betac.CaskManager;
import com.caspian.betac.CaspianDownloadManager;
import com.caspian.betac.GitHubUpdateManager;
import com.caspian.betac.MainActivity;
import com.caspian.betac.WaveguardShield;
import com.caspian.betac.browser.BrowserPreferences;
import com.caspian.betac.prefs.FlowPreferences;
import com.caspian.betac.security.OriginVerifier;
import com.caspian.betac.tabs.TabSwitcherController;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.List;

/**
 * Adapter binding {@link BridgePorts} to concrete {@link MainActivity} and Android platform services.
 */
public final class MainActivityBridgeAdapter implements
        BridgePorts.HostPort,
        BridgePorts.SettingsPort,
        BridgePorts.TabPort,
        BridgePorts.WaveguardPort,
        BridgePorts.MediaPort,
        BridgePorts.ExportPort {

    private final MainActivity activity;
    private final FlowPreferences flowPreferences;
    private final BridgePorts bundle;
    private Toast activeToast;

    public MainActivityBridgeAdapter(MainActivity activity, FlowPreferences flowPreferences) {
        this.activity = activity;
        this.flowPreferences = flowPreferences;
        this.bundle = new BridgePorts(this, this, this, this, this, this);
    }

    public BridgePorts ports() {
        return bundle;
    }

    // ---- HostPort ----

    @Override
    public void runOnUiThread(Runnable action) {
        if (activity != null && action != null) {
            activity.runOnUiThread(action);
        }
    }

    @Override
    public String getCallerUrl(Integer boundTabId) {
        if (activity == null) return "";
        if (boundTabId == null) {
            return OriginVerifier.CONTROL_SHEET_URL;
        }
        TabSwitcherController.TabItem tab = activity.getTabById(boundTabId);
        if (tab != null) {
            if (tab.webView != null && tab.webView.getUrl() != null && !tab.webView.getUrl().isEmpty()) {
                return tab.webView.getUrl();
            }
            return tab.url != null ? tab.url : "";
        }
        return "";
    }

    @Override
    public String getAppVersionName() {
        if (activity == null) return "1.0.2-BetaC";
        try {
            PackageInfo pInfo = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return pInfo != null && pInfo.versionName != null ? pInfo.versionName : "1.0.2-BetaC";
        } catch (Exception e) {
            return "1.0.2-BetaC";
        }
    }

    @Override
    public FlowPreferences preferences() {
        return flowPreferences;
    }

    @Override
    public void copyToClipboard(String text) {
        if (activity == null) return;
        try {
            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Caspian Text", text);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                showToast("Copied to clipboard!");
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void showToast(String message) {
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            try {
                if (activeToast != null) activeToast.cancel();
                activeToast = Toast.makeText(activity, message, Toast.LENGTH_SHORT);
                activeToast.show();
            } catch (Exception ignored) {
            }
        });
    }

    @Override
    public void evaluateControlSheetJs(String js) {
        if (activity != null && js != null) {
            activity.evaluateJavascriptInControlSheet(js);
        }
    }

    @Override
    public void evaluateActiveTabJs(String js) {
        if (activity != null && js != null) {
            activity.evaluateJavascriptInActiveTab(js);
        }
    }

    // ---- SettingsPort ----

    @Override
    public BrowserPreferences browserPreferences() {
        return activity != null ? activity.browserPreferences() : null;
    }

    @Override
    public void setMasterSfxMuted(boolean muted) {
        activity.setMasterSfxMuted(muted);
    }

    @Override
    public void setBrowserTone(String color) {
        activity.setBrowserTone(color);
    }

    @Override
    public void setAdBlockEnabled(boolean enabled) {
        activity.setAdBlockEnabled(enabled);
    }

    @Override
    public void toggleHostTheme(boolean isDark) {
        activity.toggleHostTheme(isDark);
    }

    @Override
    public void setThemeMode(String mode) {
        activity.setThemeMode(mode);
    }

    @Override
    public void setBrowserPalette(String start, String end) {
        activity.setBrowserPalette(start, end);
    }

    @Override
    public void openUpdateMenu() {
        activity.openCaspianUpdateMenu();
    }

    @Override
    public void checkForAppUpdates(boolean isManual) {
        if (activity == null) return;
        if (isManual) {
            showToast("🔍 Checking GitHub for updates...");
        }
        GitHubUpdateManager updateManager = new GitHubUpdateManager(activity);
        updateManager.checkForUpdates(isManual, new GitHubUpdateManager.UpdateCheckCallback() {
            @Override
            public void onResult(GitHubUpdateManager.UpdateInfo info) {
                evaluateControlSheetJs("if(window.onUpdateCheckResult) window.onUpdateCheckResult(" + info.toJson().toString() + ");");
            }

            @Override
            public void onError(String message) {
                activity.runOnUiThread(() -> {
                    if (isManual) {
                        AlertDialog.Builder b = new AlertDialog.Builder(activity);
                        b.setTitle("⚠️ Update Check Notice");
                        b.setMessage("Could not reach GitHub:\n" + message + "\n\nPlease check your internet connection and try again.");
                        b.setPositiveButton("OK", null);
                        b.show();
                    }
                });
                evaluateControlSheetJs("if(window.onUpdateCheckError) window.onUpdateCheckError(" + JSONObject.quote(message) + ");");
            }
        });
    }

    @Override
    public void downloadAndInstallUpdate(String apkUrl, String apkFileName) {
        if (activity == null) return;
        GitHubUpdateManager updateManager = new GitHubUpdateManager(activity);
        updateManager.downloadApk(apkUrl, apkFileName, new GitHubUpdateManager.DownloadCallback() {
            @Override
            public void onProgress(int percent, long downloadedBytes, long totalBytes) {
                evaluateControlSheetJs("if(window.onUpdateDownloadProgress) window.onUpdateDownloadProgress(" + percent + ", " + downloadedBytes + ", " + totalBytes + ");");
            }

            @Override
            public void onComplete(File apkFile) {
                activity.runOnUiThread(() -> {
                    boolean initiated = updateManager.installApk(activity, apkFile);
                    evaluateControlSheetJs("if(window.onUpdateDownloadComplete) window.onUpdateDownloadComplete(" + initiated + ");");
                });
            }

            @Override
            public void onError(String message) {
                evaluateControlSheetJs("if(window.onUpdateDownloadError) window.onUpdateDownloadError(" + JSONObject.quote(message) + ");");
            }
        });
    }

    @Override
    public int getActionButtonClickCount() {
        return activity.getActionButtonClickCount();
    }

    @Override
    public void toggleGoogleSearchDock(boolean enabled) {
        activity.toggleGoogleSearchDock(enabled);
    }

    @Override
    public void toggleFloatingYouTubeRemote(boolean enabled) {
        activity.toggleFloatingYouTubeRemote(enabled);
    }

    @Override
    public void toggleChatGPTDock(boolean enabled) {
        activity.toggleChatGPTDock(enabled);
    }

    @Override
    public void toggleGeminiDock(boolean enabled) {
        activity.toggleGeminiDock(enabled);
    }

    @Override
    public void setGoogleDockAutoCollapse(boolean enabled) {
        activity.setGoogleDockAutoCollapse(enabled);
    }

    @Override
    public void setYtRemoteAutoCollapse(boolean enabled) {
        activity.setYtRemoteAutoCollapse(enabled);
    }

    @Override
    public void setChatgptDockAutoCollapse(boolean enabled) {
        activity.setChatgptDockAutoCollapse(enabled);
    }

    @Override
    public void setGeminiDockAutoCollapse(boolean enabled) {
        activity.setGeminiDockAutoCollapse(enabled);
    }

    @Override
    public void playAssetSound(String assetPath) {
        activity.playAssetSound(assetPath);
    }

    @Override
    public void setSfxVolume(float volume) {
        activity.setSfxVolume(volume);
    }

    @Override
    public void playHaptic(String soundType) {
        activity.playUiFeedbackSound(soundType);
    }

    @Override
    public void applyPruningSettings(int limit, String mode, boolean enabled) {
        activity.applyPruningSettings(limit, mode, enabled);
    }

    @Override
    public void setDefaultSearchEngine(String engineName) {
        activity.setDefaultSearchEngine(engineName);
    }

    @Override
    public void openBrowserSettings() {
        activity.openBrowserSettings();
    }

    @Override
    public void openDownloadsManagerModal() {
        activity.openDownloadsManagerModal();
    }

    @Override
    public void hideDownloadsManagerModal() {
        activity.hideDownloadsManagerModal();
    }

    @Override
    public void openBrowserTool(String tool) {
        activity.openBrowserTool(tool);
    }

    @Override
    public void backFromBrowserPanel() {
        activity.backFromBrowserPanel();
    }

    @Override
    public void hideControlSheet() {
        activity.hideControlSheet();
    }

    @Override
    public void openControlSheet() {
        activity.openControlSheet();
    }

    @Override
    public void setPageZoom(int zoomPercent) {
        activity.setPageZoom(zoomPercent);
    }

    @Override
    public int getPageZoom() {
        return activity.getPageZoom();
    }

    @Override
    public void setPodShape(String shape) {
        activity.setPodShape(shape);
    }

    @Override
    public void setPodScale(float scale) {
        activity.setPodScale(scale);
    }

    @Override
    public void setPodColor(String hexColor) {
        activity.setPodColor(hexColor);
    }

    @Override
    public void setPodOpacity(float opacity) {
        activity.setPodOpacity(opacity);
    }

    @Override
    public String getPodStartColor() {
        return activity.getPodStartColor();
    }

    @Override
    public String getPodEndColor() {
        return activity.getPodEndColor();
    }

    @Override
    public String getPodSettingsJson() {
        return activity.getPodSettingsJson();
    }

    @Override
    public void setWidgetScale(String type, float scale) {
        activity.applyWidgetScale(type, scale);
    }

    @Override
    public void applyFloatingTheme(String startHex, String endHex, String shape) {
        activity.applyFloatingTheme(startHex, endHex, shape);
    }

    @Override
    public void startDebugRecording() {
        activity.startDebugRecording();
    }

    @Override
    public void stopAndSaveDebugLog() {
        activity.stopAndSaveDebugLog();
    }

    @Override
    public boolean isDebugRecordingActive() {
        return activity.isDebugRecordingActive();
    }

    @Override
    public void setOmniboxPosition(String position) {
        activity.setOmniboxPosition(position);
    }

    @Override
    public String getOmniboxPosition() {
        return activity.getOmniboxPosition();
    }

    @Override
    public void setOmniboxMenuStyle(String style) {
        activity.setOmniboxMenuStyle(style);
    }

    @Override
    public String getOmniboxMenuStyle() {
        return activity.getOmniboxMenuStyle();
    }

    @Override
    public void setTabSwitcherViewStyle(String style) {
        activity.setTabSwitcherViewStyle(style);
    }

    @Override
    public String getTabSwitcherViewStyle() {
        return activity.getTabSwitcherViewStyle();
    }

    @Override
    public void setOmniboxScrollMode(String mode) {
        activity.setOmniboxScrollMode(mode);
    }

    @Override
    public String getOmniboxScrollMode() {
        return activity.getOmniboxScrollMode();
    }

    @Override
    public void setTabStripEnabled(boolean enabled) {
        activity.setTabStripEnabled(enabled);
    }

    @Override
    public boolean isTabStripEnabled() {
        return activity.isTabStripEnabled();
    }

    @Override
    public void setInterfaceDensity(String density) {
        activity.setInterfaceDensity(density);
    }

    @Override
    public String getInterfaceDensity() {
        return activity.getInterfaceDensity();
    }

    @Override
    public void showBrowserActionGrid() {
        activity.showBrowserActionGrid();
    }

    @Override
    public void resetCardGridLayout() {
        activity.resetCardGridLayout();
    }

    @Override
    public void showBrowserMenuList() {
        activity.showBrowserMenuList(null);
    }

    // ---- TabPort ----

    @Override
    public String getOpenTabsJson() {
        return activity.getOpenTabsJson();
    }

    @Override
    public void switchToTab(int tabId) {
        activity.switchToTab(tabId);
    }

    @Override
    public void closeTab(int tabId) {
        activity.closeTab(tabId);
    }

    @Override
    public void closeMultipleTabs(List<Integer> ids) {
        activity.closeMultipleTabs(ids);
    }

    @Override
    public void restoreLastClosedGroupTabs() {
        activity.restoreLastClosedGroupTabs();
    }

    @Override
    public void setGroupTabsFavorite(List<Integer> ids, boolean isFav) {
        activity.setGroupTabsFavorite(ids, isFav);
    }

    @Override
    public void closeAllTabs() {
        activity.closeAllTabs();
    }

    @Override
    public void addNewTab(String service, String prompt) {
        activity.addNewTab(service, prompt);
    }

    @Override
    public void addNewTab(String service, String prompt, String url, boolean isIncognito) {
        activity.addNewTab(service, prompt, url, isIncognito);
    }

    @Override
    public void addNewIncognitoTab() {
        activity.addNewIncognitoTab();
    }

    @Override
    public void switchActiveTabService(String service) {
        activity.switchActiveTabService(service);
    }

    @Override
    public void navigateUrl(String url) {
        activity.navigateUrl(url);
    }

    @Override
    public void showSoftKeyboardForCurrentTab() {
        activity.showSoftKeyboardForCurrentTab();
    }

    @Override
    public void openInOtherSplitPane(String url) {
        activity.openInOtherSplitPane(url);
    }

    @Override
    public void separateSplitTabs(int tabId) {
        activity.separateSplitTabs(tabId);
    }

    @Override
    public void toggleDesktopMode(int tabId) {
        activity.toggleDesktopMode(tabId);
    }

    @Override
    public void toggleReaderMode() {
        activity.toggleReaderMode();
    }

    @Override
    public void toggleSplitView() {
        activity.toggleSplitView();
    }

    @Override
    public void reloadTab(int tabId) {
        activity.reloadTab(tabId);
    }

    @Override
    public void reloadActiveTab() {
        activity.reloadActiveTab();
    }

    @Override
    public void reloadActiveTabOrHub() {
        activity.reloadActiveTabOrHub();
    }

    @Override
    public void toggleTabFavorite(int tabId) {
        activity.toggleTabFavorite(tabId);
    }

    @Override
    public void toggleTabMute(int tabId) {
        activity.toggleTabMute(tabId);
    }

    @Override
    public void updateTabDetails(int tabId, String nickname, String url, String targetCaskId) {
        activity.updateTabDetails(tabId, nickname, url, targetCaskId);
    }

    @Override
    public void changeTabCask(int tabId, String targetCaskId) {
        activity.changeTabCask(tabId, targetCaskId);
    }

    @Override
    public void changeActiveTabCask(String targetCaskId) {
        TabSwitcherController.TabItem currentTab = activity.getActiveOrDominantTab();
        if (currentTab != null) {
            activity.changeTabCask(currentTab.id, targetCaskId);
        }
    }

    @Override
    public void restoreLastClosedTab() {
        activity.restoreLastClosedTab();
    }

    @Override
    public boolean hasClosedTabsToUndo() {
        return activity.hasClosedTabsToUndo();
    }

    @Override
    public void reorderTabs(String newIdsJson) {
        activity.reorderTabs(newIdsJson);
    }

    @Override
    public void onTabGroupsSynced() {
        activity.onTabGroupsSynced();
    }

    @Override
    public void pickWallpaperFromGallery() {
        activity.pickWallpaperFromGallery();
    }

    @Override
    public String getCaspianCasksJson() {
        try {
            return new CaskManager(activity).getCasksPayloadJson();
        } catch (Exception e) {
            return "{\"activeCaskId\":\"cask_caspian\",\"casks\":[]}";
        }
    }

    @Override
    public boolean switchCaspianCask(String caskId) {
        if (caskId == null) return false;
        try {
            CaskManager manager = new CaskManager(activity);
            manager.switchCask(caskId, () -> activity.runOnUiThread(() -> {
                CaskManager.CaskItem active = manager.getActiveCask();
                showToast(active.icon + " Switched to " + active.name + "! ✨");
                changeActiveTabCask(caskId);
                activity.reloadActiveTabOrHub();
                notifyCasksUpdated(manager);
            }));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean createCaspianCask(String name, String icon, String colorHex) {
        try {
            CaskManager manager = new CaskManager(activity);
            boolean created = manager.createCask(name, icon, colorHex);
            if (created) {
                activity.runOnUiThread(() -> {
                    showToast("🌊 Cask '" + name + "' created!");
                    notifyCasksUpdated(manager);
                });
            }
            return created;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean deleteCaspianCask(String caskId) {
        if (caskId == null) return false;
        try {
            CaskManager manager = new CaskManager(activity);
            boolean deleted = manager.deleteCask(caskId);
            if (deleted) {
                activity.runOnUiThread(() -> {
                    showToast("Cask deleted.");
                    notifyCasksUpdated(manager);
                });
            }
            return deleted;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean renameCaspianCask(String caskId, String newName, String newIcon, String newColor) {
        if (caskId == null) return false;
        try {
            CaskManager manager = new CaskManager(activity);
            boolean renamed = manager.renameCask(caskId, newName, newIcon, newColor);
            if (renamed) {
                activity.runOnUiThread(() -> notifyCasksUpdated(manager));
            }
            return renamed;
        } catch (Exception e) {
            return false;
        }
    }

    private void notifyCasksUpdated(CaskManager manager) {
        String payload = manager.getCasksPayloadJson();
        String js = "if(window.onCaspianCasksUpdated) window.onCaspianCasksUpdated(" + JSONObject.quote(payload) + ");";
        evaluateControlSheetJs(js);
        evaluateActiveTabJs(js);
    }

    @Override
    public void startCaspianWhirlpool() {
        activity.startCaspianWhirlpool();
    }

    // ---- WaveguardPort ----

    @Override
    public void setWaveguardSetting(String key, boolean val) {
        WaveguardShield shield = activity.getWaveguardShield();
        if (shield != null) {
            if ("trackers".equalsIgnoreCase(key) || "global".equalsIgnoreCase(key)) {
                shield.setGlobalEnabled(val);
            } else if ("cosmetic".equalsIgnoreCase(key)) {
                shield.setCosmeticEnabled(val);
            } else if ("defuser".equalsIgnoreCase(key)) {
                shield.setDefuserEnabled(val);
            } else if ("popups".equalsIgnoreCase(key) || "easyprivacy".equalsIgnoreCase(key)) {
                shield.setEasyPrivacyEnabled(val);
            }
        }
        activity.runOnUiThread(() -> {
            activity.updateOmniboxState();
            activity.syncWaveguardToControlWeb();
        });
    }

    @Override
    public String getWaveguardStatsJson() {
        WaveguardShield shield = activity.getWaveguardShield();
        return shield != null ? shield.getStatusJson().toString() : "{}";
    }

    @Override
    public int getWaveguardTotalBlocked() {
        WaveguardShield shield = activity.getWaveguardShield();
        if (shield == null) return 0;
        try {
            return shield.getBlockedCount();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    @Override
    public int getBlockedAdsCount() {
        return activity.getBlockedAdsCount();
    }

    @Override
    public void toggleWaveguard() {
        activity.toggleWaveguardShield();
    }

    @Override
    public void showWaveguardFlyout() {
        activity.hideControlSheet();
        activity.showWaveguardFlyout();
    }

    @Override
    public void updateWaveguardLists() {
        WaveguardShield shield = activity.getWaveguardShield();
        if (shield != null) {
            shield.checkForUpdates((success, newCount, msg) -> activity.runOnUiThread(() -> {
                showToast(msg);
                evaluateControlSheetJs("if (typeof syncWaveguardUI === 'function') syncWaveguardUI();");
            }));
        }
    }

    // ---- MediaPort ----

    @Override
    public void applyTimelineDefaultBehavior(String behavior) {
        activity.applyTimelineDefaultBehavior(behavior);
    }

    @Override
    public void updateMediaMetadata(Integer tabId, String title, String thumbnailUrl) {
        activity.updateMediaMetadata(tabId, title, thumbnailUrl);
    }

    @Override
    public void updateMediaMetadataExtended(Integer tabId, String title, String artist, String thumbnailUrl) {
        activity.updateMediaMetadata(tabId, title, artist, thumbnailUrl);
    }

    @Override
    public void updateMediaPlaybackModes(int repeatMode, boolean shuffleOn) {
        activity.updateMediaPlaybackModes(repeatMode, shuffleOn);
    }

    @Override
    public void triggerVoiceSearch() {
        activity.startVoiceRecognition();
    }

    @Override
    public void updateYouTubeLiveState(boolean isPlaying, boolean isMuted, Integer tabId) {
        activity.updateYouTubeLiveState(isPlaying, isMuted, tabId);
    }

    @Override
    public void togglePlayYouTube() {
        activity.togglePlayYouTube();
    }

    @Override
    public void toggleFullscreenYouTube() {
        activity.toggleFullscreenYouTube();
    }

    @Override
    public void showYouTubePlayerControls() {
        activity.showYouTubePlayerControls();
    }

    @Override
    public void showYouTubeSettingsMenu() {
        activity.showYouTubeSettingsMenu();
    }

    @Override
    public void updateYouTubeTimeLive(Integer tabId, double currentTime, double duration) {
        activity.updateYouTubeTimeLive(tabId, currentTime, duration);
    }

    @Override
    public void handleYouTubeVideoEnded(Integer tabId) {
        activity.handleYouTubeVideoEnded(tabId);
    }

    @Override
    public void toggleMuteYouTube() {
        activity.toggleMuteYouTube();
    }

    @Override
    public void seekYouTube(double seconds) {
        activity.seekYouTube(seconds);
    }

    @Override
    public void setYouTubeSpeed(double speed) {
        activity.setYouTubeSpeed(speed);
    }

    @Override
    public void setYouTubeQuality(String quality) {
        activity.setYouTubeQuality(quality);
    }

    @Override
    public String getWhisperModelStatus(String tier) {
        return activity.getWhisperModelStatus(tier);
    }

    @Override
    public long getWhisperModelSize(String tier) {
        return activity.getWhisperModelSize(tier);
    }

    @Override
    public void downloadWhisperModel(String tier) {
        activity.downloadWhisperModel(tier);
    }

    @Override
    public void deleteWhisperModel(String tier) {
        activity.deleteWhisperModel(tier);
    }

    @Override
    public void handleScrobbyPlayerState(String stateJson) {
        activity.handleScrobbyPlayerState(stateJson);
    }

    // ---- ExportPort ----

    @Override
    public void exportCurrentTab(String format) {
        activity.performExportOnMainWebView(format);
    }

    @Override
    public void showExportOptions() {
        activity.showPrintAndExportDialog(activity.getActiveOrDominantTab());
    }

    @Override
    public void onConversationExtracted(String jsonStr, String fmt) {
        activity.handleExtractedConversation(jsonStr, fmt);
    }

    @Override
    public void downloadFile(String fileName, String content, String mimeType) {
        activity.downloadFile(fileName, content, mimeType);
    }

    @Override
    public void printHtml(String jobName, String htmlContent) {
        activity.printHtml(jobName, htmlContent);
    }

    @Override
    public void printPage() {
        activity.printPage();
    }

    @Override
    public void handleAskAiFromPdf(String text, String targetService) {
        activity.handleAskAiFromPdf(text, targetService);
    }

    @Override
    public void handleAskAiFromPdfWithImage(String text, String base64Image, String targetService) {
        activity.handleAskAiFromPdfWithImage(text, base64Image, targetService);
    }

    @Override
    public void launchGoogleLensWithBase64(String base64Image) {
        activity.launchGoogleLensWithBase64(base64Image);
    }

    @Override
    public void copyImageToClipboard(String base64Image) {
        activity.copyImageToClipboard(base64Image);
    }

    @Override
    public String getPdfBase64(String path) {
        try {
            File f = new File(path);
            if (!f.exists() || !f.canRead()) return "";
            byte[] bytes = new byte[(int) f.length()];
            try (FileInputStream fis = new FileInputStream(f)) {
                fis.read(bytes);
            }
            return Base64.encodeToString(bytes, Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    public void startDownload(String url, String userAgent, String contentDisposition, String mimeType) {
        CaspianDownloadManager.getInstance(activity).enqueueDownload(url, userAgent, contentDisposition, mimeType, -1);
    }

    @Override
    public void pauseDownload(String downloadId) {
        CaspianDownloadManager.getInstance(activity).pauseDownload(downloadId);
    }

    @Override
    public void resumeDownload(String downloadId) {
        CaspianDownloadManager.getInstance(activity).resumeDownload(downloadId);
    }

    @Override
    public void cancelDownload(String downloadId) {
        CaspianDownloadManager.getInstance(activity).cancelDownload(downloadId);
    }

    @Override
    public boolean openDownloadedFile(String downloadId) {
        activity.runOnUiThread(() -> CaspianDownloadManager.getInstance(activity).openFile(downloadId));
        return true;
    }

    @Override
    public boolean shareDownloadedFile(String downloadId) {
        activity.runOnUiThread(() -> CaspianDownloadManager.getInstance(activity).shareFile(downloadId));
        return true;
    }

    @Override
    public void deleteDownload(String downloadId, boolean deleteFile) {
        CaspianDownloadManager.getInstance(activity).deleteDownload(downloadId, deleteFile);
    }

    @Override
    public void clearCompletedDownloads() {
        CaspianDownloadManager.getInstance(activity).clearCompletedDownloads();
    }

    @Override
    public String getDownloadsJson() {
        return CaspianDownloadManager.getInstance(activity).getDownloadsJson();
    }

    @Override
    public void openDownloadsFolder() {
        activity.runOnUiThread(() -> CaspianDownloadManager.getInstance(activity).openDownloadsFolder());
    }

    @Override
    public void saveBlobChunk(String downloadId, String filename, String mimeType, String base64Data, boolean isLast) {
        CaspianDownloadManager.getInstance(activity).saveBlobChunk(downloadId, filename, mimeType, base64Data, isLast);
    }
}
