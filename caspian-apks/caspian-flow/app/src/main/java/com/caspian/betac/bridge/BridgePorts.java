package com.caspian.betac.bridge;

import com.caspian.betac.browser.BrowserPreferences;
import com.caspian.betac.prefs.FlowPreferences;

import java.util.List;

/**
 * Domain ports separating {@link com.caspian.betac.CaspianBridge} from concrete Android
 * activities and platform storage APIs.
 */
public final class BridgePorts {

    public interface HostPort {
        void runOnUiThread(Runnable action);

        String getCallerUrl(Integer boundTabId);

        String getAppVersionName();

        FlowPreferences preferences();

        void copyToClipboard(String text);

        void showToast(String message);

        void evaluateControlSheetJs(String js);

        void evaluateActiveTabJs(String js);
    }

    public interface SettingsPort {
        BrowserPreferences browserPreferences();

        void setMasterSfxMuted(boolean muted);

        void setBrowserTone(String color);

        void setAdBlockEnabled(boolean enabled);

        void toggleHostTheme(boolean isDark);

        void setThemeMode(String mode);

        void setBrowserPalette(String start, String end);

        void openUpdateMenu();

        void checkForAppUpdates(boolean isManual);

        void downloadAndInstallUpdate(String apkUrl, String apkFileName);

        int getActionButtonClickCount();

        void toggleGoogleSearchDock(boolean enabled);

        void toggleFloatingYouTubeRemote(boolean enabled);

        void toggleChatGPTDock(boolean enabled);

        void toggleGeminiDock(boolean enabled);

        void setGoogleDockAutoCollapse(boolean enabled);

        void setYtRemoteAutoCollapse(boolean enabled);

        void setChatgptDockAutoCollapse(boolean enabled);

        void setGeminiDockAutoCollapse(boolean enabled);

        void playAssetSound(String assetPath);

        void setSfxVolume(float volume);

        void playHaptic(String soundType);

        void applyPruningSettings(int limit, String mode, boolean enabled);

        void setDefaultSearchEngine(String engineName);

        void openBrowserSettings();

        void openDownloadsManagerModal();

        void hideDownloadsManagerModal();

        void openBrowserTool(String tool);

        void backFromBrowserPanel();

        void hideControlSheet();

        void openControlSheet();

        void setPageZoom(int zoomPercent);

        int getPageZoom();

        void setPodShape(String shape);

        void setPodScale(float scale);

        void setPodColor(String hexColor);

        void setPodOpacity(float opacity);

        String getPodStartColor();

        String getPodEndColor();

        String getPodSettingsJson();

        void setWidgetScale(String type, float scale);

        void applyFloatingTheme(String startHex, String endHex, String shape);

        void startDebugRecording();

        void stopAndSaveDebugLog();

        boolean isDebugRecordingActive();

        void setOmniboxPosition(String position);

        String getOmniboxPosition();

        void setOmniboxMenuStyle(String style);

        String getOmniboxMenuStyle();

        void setTabSwitcherViewStyle(String style);

        String getTabSwitcherViewStyle();

        void setOmniboxScrollMode(String mode);

        String getOmniboxScrollMode();

        void setTabStripEnabled(boolean enabled);

        boolean isTabStripEnabled();

        void setInterfaceDensity(String density);

        String getInterfaceDensity();

        void showBrowserActionGrid();

        void resetCardGridLayout();

        void showBrowserMenuList();
    }

    public interface TabPort {
        String getOpenTabsJson();

        void switchToTab(int tabId);

        void closeTab(int tabId);

        void closeMultipleTabs(List<Integer> ids);

        void restoreLastClosedGroupTabs();

        void setGroupTabsFavorite(List<Integer> ids, boolean isFav);

        void closeAllTabs();

        void addNewTab(String service, String prompt);

        void addNewTab(String service, String prompt, String url, boolean isIncognito);

        void addNewIncognitoTab();

        void switchActiveTabService(String service);

        void navigateUrl(String url);

        void showSoftKeyboardForCurrentTab();

        void openInOtherSplitPane(String url);

        void separateSplitTabs(int tabId);

        void toggleDesktopMode(int tabId);

        void toggleReaderMode();

        void toggleSplitView();

        void reloadTab(int tabId);

        void reloadActiveTab();

        void reloadActiveTabOrHub();

        void toggleTabFavorite(int tabId);

        void toggleTabMute(int tabId);

        void updateTabDetails(int tabId, String nickname, String url, String targetCaskId);

        void changeTabCask(int tabId, String targetCaskId);

        void changeActiveTabCask(String targetCaskId);

        void restoreLastClosedTab();

        boolean hasClosedTabsToUndo();

        void reorderTabs(String newIdsJson);

        void onTabGroupsSynced();

        void pickWallpaperFromGallery();

        String getCaspianCasksJson();

        boolean switchCaspianCask(String caskId);

        boolean createCaspianCask(String name, String icon, String colorHex);

        boolean deleteCaspianCask(String caskId);

        boolean renameCaspianCask(String caskId, String newName, String newIcon, String newColor);

        void startCaspianWhirlpool();
    }

    public interface WaveguardPort {
        void setWaveguardSetting(String key, boolean val);

        String getWaveguardStatsJson();

        int getWaveguardTotalBlocked();

        int getBlockedAdsCount();

        void toggleWaveguard();

        void showWaveguardFlyout();

        void updateWaveguardLists();
    }

    public interface MediaPort {
        void applyTimelineDefaultBehavior(String behavior);

        void updateMediaMetadata(Integer tabId, String title, String thumbnailUrl);

        void updateMediaMetadataExtended(Integer tabId, String title, String artist, String thumbnailUrl);

        void updateMediaPlaybackModes(int repeatMode, boolean shuffleOn);

        void triggerVoiceSearch();

        void updateYouTubeLiveState(boolean isPlaying, boolean isMuted, Integer tabId);

        void togglePlayYouTube();

        void toggleFullscreenYouTube();

        void showYouTubePlayerControls();

        void showYouTubeSettingsMenu();

        void updateYouTubeTimeLive(Integer tabId, double currentTime, double duration);

        void handleYouTubeVideoEnded(Integer tabId);

        void toggleMuteYouTube();

        void seekYouTube(double seconds);

        void setYouTubeSpeed(double speed);

        void setYouTubeQuality(String quality);

        String getWhisperModelStatus(String tier);

        long getWhisperModelSize(String tier);

        void downloadWhisperModel(String tier);

        void deleteWhisperModel(String tier);

        void handleScrobbyPlayerState(String stateJson);
    }

    public interface ExportPort {
        void exportCurrentTab(String format);

        void showExportOptions();

        void onConversationExtracted(String jsonStr, String fmt);

        void downloadFile(String fileName, String content, String mimeType);

        void printHtml(String jobName, String htmlContent);

        void printPage();

        void handleAskAiFromPdf(String text, String targetService);

        void handleAskAiFromPdfWithImage(String text, String base64Image, String targetService);

        void launchGoogleLensWithBase64(String base64Image);

        void copyImageToClipboard(String base64Image);

        String getPdfBase64(String path);

        void startDownload(String url, String userAgent, String contentDisposition, String mimeType);

        void pauseDownload(String downloadId);

        void resumeDownload(String downloadId);

        void cancelDownload(String downloadId);

        boolean openDownloadedFile(String downloadId);

        boolean shareDownloadedFile(String downloadId);

        void deleteDownload(String downloadId, boolean deleteFile);

        void clearCompletedDownloads();

        String getDownloadsJson();

        void openDownloadsFolder();

        void saveBlobChunk(String downloadId, String filename, String mimeType, String base64Data, boolean isLast);
    }

    private final HostPort host;
    private final SettingsPort settings;
    private final TabPort tabs;
    private final WaveguardPort waveguard;
    private final MediaPort media;
    private final ExportPort export;

    public BridgePorts(
            HostPort host,
            SettingsPort settings,
            TabPort tabs,
            WaveguardPort waveguard,
            MediaPort media,
            ExportPort export) {
        this.host = host;
        this.settings = settings;
        this.tabs = tabs;
        this.waveguard = waveguard;
        this.media = media;
        this.export = export;
    }

    public HostPort host() {
        return host;
    }

    public SettingsPort settings() {
        return settings;
    }

    public TabPort tabs() {
        return tabs;
    }

    public WaveguardPort waveguard() {
        return waveguard;
    }

    public MediaPort media() {
        return media;
    }

    public ExportPort export() {
        return export;
    }
}
