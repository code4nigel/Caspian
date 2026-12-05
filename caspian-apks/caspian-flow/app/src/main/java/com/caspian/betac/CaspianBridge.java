package com.caspian.betac;

import android.webkit.JavascriptInterface;

import com.caspian.betac.bridge.BridgePorts;
import com.caspian.betac.browser.BrowserPreferences;
import com.caspian.betac.prefs.FlowPreferences;
import com.caspian.betac.security.BridgeSecurityPolicy;
import com.caspian.betac.security.OriginVerifier;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * WebView Javascript-to-Native bridge decoupled from concrete Android activities via
 * {@link BridgePorts} and guarded on 100% of {@link JavascriptInterface} entry points
 * by {@link BridgeSecurityPolicy}.
 */
public class CaspianBridge {

    private final BridgePorts ports;
    private final Integer boundTabId;

    public CaspianBridge(BridgePorts ports) {
        this.ports = ports;
        this.boundTabId = null;
    }

    public CaspianBridge(BridgePorts ports, int tabId) {
        this.ports = ports;
        this.boundTabId = tabId;
    }

    private String getCallerUrl() {
        if (ports == null || ports.host() == null) return "";
        if (boundTabId == null) {
            return OriginVerifier.CONTROL_SHEET_URL;
        }
        String url = ports.host().getCallerUrl(boundTabId);
        return url != null ? url : "";
    }

    private boolean isAuthorized(String method, BridgeSecurityPolicy.Category category) {
        boolean isControlSheet = (boundTabId == null);
        return BridgeSecurityPolicy.isAuthorized(method, category, getCallerUrl(), isControlSheet);
    }

    private void runOnUi(Runnable action) {
        if (ports != null && ports.host() != null && action != null) {
            ports.host().runOnUiThread(action);
        }
    }

    private FlowPreferences prefs() {
        return (ports != null && ports.host() != null) ? ports.host().preferences() : null;
    }

    @JavascriptInterface
    public void savePref(String key, String val) {
        if (!isAuthorized("savePref", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs == null || key == null) return;
        flowPrefs.putString(key, val);
        if ("master_sfx_muted".equals(key) || "sound_muted".equals(key)) {
            runOnUi(() -> ports.settings().setMasterSfxMuted("true".equalsIgnoreCase(val)));
        }
        if ("caspian_tab_groups".equals(key)) {
            runOnUi(() -> ports.tabs().onTabGroupsSynced());
        }
    }

    @JavascriptInterface
    public void setMasterSfxMuted(boolean muted) {
        if (!isAuthorized("setMasterSfxMuted", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports == null || ports.settings() == null) return;
        runOnUi(() -> ports.settings().setMasterSfxMuted(muted));
    }

    @JavascriptInterface
    public void toggleMasterMute(boolean muted) {
        if (!isAuthorized("toggleMasterMute", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports == null || ports.settings() == null) return;
        runOnUi(() -> ports.settings().setMasterSfxMuted(muted));
    }

    @JavascriptInterface
    public String getPref(String key, String fallback) {
        if (!isAuthorized("getPref", BridgeSecurityPolicy.Category.LOCAL_UI)) return fallback;
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs == null || key == null) return fallback;
        return flowPrefs.getString(key, fallback);
    }

    @JavascriptInterface
    public void saveSetting(String key, String val) {
        if (!isAuthorized("saveSetting", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports == null || ports.settings() == null || key == null) return;
        if ("theme_bg_color".equals(key)) {
            if (boundTabId == null) {
                runOnUi(() -> ports.settings().setBrowserTone(val));
            }
            return;
        }
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs != null) {
            flowPrefs.putString(key, val);
        }
        if ("adblock_enabled".equals(key) || "waveguard_enabled".equals(key)) {
            runOnUi(() -> ports.settings().setAdBlockEnabled(!"false".equalsIgnoreCase(val)));
        }
        if ("themeMode".equals(key) || "theme".equals(key)) {
            boolean isDark = !"light".equalsIgnoreCase(val);
            runOnUi(() -> ports.settings().toggleHostTheme(isDark));
        }
    }

    @JavascriptInterface
    public void setBrowserPalette(String start, String end) {
        if (!isAuthorized("setBrowserPalette", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            runOnUi(() -> ports.settings().setBrowserPalette(start, end));
        }
    }

    @JavascriptInterface
    public void setWaveguardSetting(String key, boolean val) {
        if (!isAuthorized("setWaveguardSetting", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.waveguard() != null) {
            ports.waveguard().setWaveguardSetting(key, val);
        }
    }

    @JavascriptInterface
    public String getWaveguardStats() {
        if (!isAuthorized("getWaveguardStats", BridgeSecurityPolicy.Category.LOCAL_UI)) return "{}";
        if (ports != null && ports.waveguard() != null) {
            return ports.waveguard().getWaveguardStatsJson();
        }
        return "{}";
    }

    @JavascriptInterface
    public void toggleWaveguard() {
        if (!isAuthorized("toggleWaveguard", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.waveguard() != null) {
            runOnUi(() -> ports.waveguard().toggleWaveguard());
        }
    }

    @JavascriptInterface
    public void openUpdateMenu() {
        if (!isAuthorized("openUpdateMenu", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().openUpdateMenu());
        }
    }

    @JavascriptInterface
    public void checkAppUpdate() {
        if (!isAuthorized("checkAppUpdate", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().openUpdateMenu());
        }
    }

    @JavascriptInterface
    public void showWaveguardFlyout() {
        if (!isAuthorized("showWaveguardFlyout", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.waveguard() != null) {
            runOnUi(() -> ports.waveguard().showWaveguardFlyout());
        }
    }

    @JavascriptInterface
    public void updateWaveguardLists() {
        if (!isAuthorized("updateWaveguardLists", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.waveguard() != null) {
            ports.waveguard().updateWaveguardLists();
        }
    }

    @JavascriptInterface
    public void applyTimelineDefaultBehavior(String behavior) {
        if (!isAuthorized("applyTimelineDefaultBehavior", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.media() != null && behavior != null) {
            runOnUi(() -> ports.media().applyTimelineDefaultBehavior(behavior));
        }
    }

    @JavascriptInterface
    public String getSettings() {
        if (!isAuthorized("getSettings", BridgeSecurityPolicy.Category.LOCAL_UI)) return "{}";
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs == null) return "{}";
        try {
            Map<String, ?> allMap = flowPrefs.getAll();
            return new JSONObject(allMap).toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    @JavascriptInterface
    public void switchService(String service) {
        if (!isAuthorized("switchService", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null && service != null) {
            runOnUi(() -> ports.tabs().switchActiveTabService(service));
        }
    }

    @JavascriptInterface
    public String getAppVersion() {
        if (!isAuthorized("getAppVersion", BridgeSecurityPolicy.Category.LOCAL_UI)) return "";
        if (ports != null && ports.host() != null) {
            return ports.host().getAppVersionName();
        }
        return "1.0.2-BetaC";
    }

    @JavascriptInterface
    public String getAppVersionName() {
        if (!isAuthorized("getAppVersionName", BridgeSecurityPolicy.Category.LOCAL_UI)) return "";
        if (ports != null && ports.host() != null) {
            return ports.host().getAppVersionName();
        }
        return "1.0.2-BetaC";
    }

    @JavascriptInterface
    public String getOpenTabs() {
        if (!isAuthorized("getOpenTabs", BridgeSecurityPolicy.Category.LOCAL_UI)) return "[]";
        return getOpenTabsJson();
    }

    @JavascriptInterface
    public String getOpenTabsJson() {
        if (!isAuthorized("getOpenTabsJson", BridgeSecurityPolicy.Category.LOCAL_UI)) return "[]";
        if (ports != null && ports.tabs() != null) {
            return ports.tabs().getOpenTabsJson();
        }
        return "[]";
    }

    @JavascriptInterface
    public void switchTab(int tabId) {
        if (!isAuthorized("switchTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().switchToTab(tabId));
        }
    }

    @JavascriptInterface
    public void closeTab(int tabId) {
        if (!isAuthorized("closeTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().closeTab(tabId));
        }
    }

    @JavascriptInterface
    public void closeMultipleTabs(String jsonIds) {
        if (!isAuthorized("closeMultipleTabs", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            try {
                JSONArray arr = new JSONArray(jsonIds);
                List<Integer> ids = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) ids.add(arr.getInt(i));
                runOnUi(() -> ports.tabs().closeMultipleTabs(ids));
            } catch (Exception ignored) {}
        }
    }

    @JavascriptInterface
    public void restoreLastClosedGroupTabs() {
        if (!isAuthorized("restoreLastClosedGroupTabs", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().restoreLastClosedGroupTabs());
        }
    }

    @JavascriptInterface
    public void setGroupTabsFavorite(String jsonIds, boolean isFav) {
        if (!isAuthorized("setGroupTabsFavorite", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            try {
                JSONArray arr = new JSONArray(jsonIds);
                List<Integer> ids = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) ids.add(arr.getInt(i));
                runOnUi(() -> ports.tabs().setGroupTabsFavorite(ids, isFav));
            } catch (Exception ignored) {}
        }
    }

    @JavascriptInterface
    public void setTabsFavorite(String jsonIds, boolean isFav) {
        if (!isAuthorized("setTabsFavorite", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        setGroupTabsFavorite(jsonIds, isFav);
    }

    @JavascriptInterface
    public void closeAllTabs() {
        if (!isAuthorized("closeAllTabs", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().closeAllTabs());
        }
    }

    @JavascriptInterface
    public void createNewTab(String service) {
        if (!isAuthorized("createNewTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        addNewTab(service, "");
    }

    @JavascriptInterface
    public void addNewTab(String service, String prompt) {
        if (!isAuthorized("addNewTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().addNewTab(service, prompt));
        }
    }

    @JavascriptInterface
    public void addNewIncognitoTab() {
        if (!isAuthorized("addNewIncognitoTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().addNewIncognitoTab());
        }
    }

    @JavascriptInterface
    public void openTab(String url) {
        if (!isAuthorized("openTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        openUrl(url);
    }

    @JavascriptInterface
    public void openNewTab(String url) {
        if (!isAuthorized("openNewTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> {
                String finalUrl = (url != null && !url.trim().isEmpty()) ? url : OriginVerifier.LAUNCH_HUB_URL;
                String service = OriginVerifier.LAUNCH_HUB_URL.equals(finalUrl) ? "hub" : "web";
                ports.tabs().addNewTab(service, null, finalUrl, false);
                if (ports.settings() != null) ports.settings().hideControlSheet();
            });
        }
    }

    @JavascriptInterface
    public void openLaunchHubInNewTab() {
        if (!isAuthorized("openLaunchHubInNewTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> {
                ports.tabs().addNewTab("hub", null, OriginVerifier.LAUNCH_HUB_URL, false);
                if (ports.settings() != null) ports.settings().hideControlSheet();
            });
        }
    }

    @JavascriptInterface
    public void showKeyboard() {
        if (!isAuthorized("showKeyboard", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().showSoftKeyboardForCurrentTab());
        }
    }

    @JavascriptInterface
    public void openUrl(String url) {
        if (!isAuthorized("openUrl", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().navigateUrl(url));
        }
    }

    @JavascriptInterface
    public int getWaveguardTotalBlocked() {
        if (!isAuthorized("getWaveguardTotalBlocked", BridgeSecurityPolicy.Category.LOCAL_UI)) return 0;
        if (ports != null && ports.waveguard() != null) {
            return ports.waveguard().getWaveguardTotalBlocked();
        }
        return 0;
    }

    @JavascriptInterface
    public void updateMediaMetadata(String title, String thumbnailUrl) {
        if (!isAuthorized("updateMediaMetadata", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null && title != null) {
            runOnUi(() -> ports.media().updateMediaMetadata(boundTabId, title, thumbnailUrl));
        }
    }

    @JavascriptInterface
    public void updateTabMediaMetadata(int tabId, String title, String thumbnailUrl) {
        if (!isAuthorized("updateTabMediaMetadata", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null && title != null) {
            Integer effectiveId = (tabId > 0) ? tabId : boundTabId;
            runOnUi(() -> ports.media().updateMediaMetadata(effectiveId, title, thumbnailUrl));
        }
    }

    @JavascriptInterface
    public void updateTabMediaMetadataExtended(int tabId, String title, String artist, String thumbnailUrl) {
        if (!isAuthorized("updateTabMediaMetadataExtended", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null && title != null) {
            Integer effectiveId = (tabId > 0) ? tabId : boundTabId;
            runOnUi(() -> ports.media().updateMediaMetadataExtended(effectiveId, title, artist, thumbnailUrl));
        }
    }

    @JavascriptInterface
    public void updateTabMediaPlaybackModes(int tabId, int repeatMode, boolean shuffleOn) {
        if (!isAuthorized("updateTabMediaPlaybackModes", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().updateMediaPlaybackModes(repeatMode, shuffleOn));
        }
    }

    @JavascriptInterface
    public void openInOtherSplit(String url) {
        if (!isAuthorized("openInOtherSplit", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().openInOtherSplitPane(url));
        }
    }

    @JavascriptInterface
    public void separateSplitTabs(int tabId) {
        if (!isAuthorized("separateSplitTabs", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().separateSplitTabs(tabId));
        }
    }

    @JavascriptInterface
    public void closeSheet() {
        if (!isAuthorized("closeSheet", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        hideControlSheet();
    }

    @JavascriptInterface
    public void hideControlSheet() {
        if (!isAuthorized("hideControlSheet", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().hideControlSheet());
        }
    }

    @JavascriptInterface
    public void openExternalUrl(String url) {
        if (!isAuthorized("openExternalUrl", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> {
                ports.tabs().addNewTab("web", "", url, false);
                if (ports.settings() != null) ports.settings().hideControlSheet();
            });
        }
    }

    @JavascriptInterface
    public void addNewTab(String service, String prompt, String url, boolean isIncognito) {
        if (!isAuthorized("addNewTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> {
                ports.tabs().addNewTab(service, prompt, url, isIncognito);
                if (ports.settings() != null) ports.settings().hideControlSheet();
            });
        }
    }

    @JavascriptInterface
    public int getActionButtonClicks() {
        if (!isAuthorized("getActionButtonClicks", BridgeSecurityPolicy.Category.LOCAL_UI)) return 0;
        if (ports == null || ports.settings() == null) return 0;
        return ports.settings().getActionButtonClickCount();
    }

    @JavascriptInterface
    public void toggleGoogleDock(boolean enabled) {
        if (!isAuthorized("toggleGoogleDock", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().toggleGoogleSearchDock(enabled));
        }
    }

    @JavascriptInterface
    public void toggleYouTubeEngine(boolean enabled) {
        if (!isAuthorized("toggleYouTubeEngine", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().toggleFloatingYouTubeRemote(enabled));
        }
    }

    @JavascriptInterface
    public void toggleChatGPTDock(boolean enabled) {
        if (!isAuthorized("toggleChatGPTDock", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().toggleChatGPTDock(enabled));
        }
    }

    @JavascriptInterface
    public void setSystemNightMode(boolean isDark) {
        if (!isAuthorized("setSystemNightMode", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setThemeMode(isDark ? "dark" : "light"));
        }
    }

    @JavascriptInterface
    public void toggleHostPageTheme(boolean isDark) {
        if (!isAuthorized("toggleHostPageTheme", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setThemeMode(isDark ? "dark" : "light"));
        }
    }

    @JavascriptInterface
    public void playAssetSound(String assetPath) {
        if (!isAuthorized("playAssetSound", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && assetPath != null) {
            ports.settings().playAssetSound(assetPath);
        }
    }

    @JavascriptInterface
    public void setSfxVolume(float volume) {
        if (!isAuthorized("setSfxVolume", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setSfxVolume(volume));
        }
    }

    @JavascriptInterface
    public void toggleDesktopMode(int tabId) {
        if (!isAuthorized("toggleDesktopMode", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().toggleDesktopMode(tabId));
        }
    }

    @JavascriptInterface
    public void toggleReaderMode() {
        if (!isAuthorized("toggleReaderMode", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().toggleReaderMode());
        }
    }

    @JavascriptInterface
    public void toggleSplitMode() {
        if (!isAuthorized("toggleSplitMode", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().toggleSplitView());
        }
    }

    @JavascriptInterface
    public void toggleAdBlock(boolean enabled) {
        if (!isAuthorized("toggleAdBlock", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setAdBlockEnabled(enabled));
        }
    }

    @JavascriptInterface
    public void applyPruningSettings(int limit, String mode, boolean enabled) {
        if (!isAuthorized("applyPruningSettings", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports == null || ports.settings() == null) return;
        runOnUi(() -> ports.settings().applyPruningSettings(limit, mode, enabled));
    }

    @JavascriptInterface
    public int getBlockedAdsCount() {
        if (!isAuthorized("getBlockedAdsCount", BridgeSecurityPolicy.Category.LOCAL_UI)) return 0;
        return (ports != null && ports.waveguard() != null) ? ports.waveguard().getBlockedAdsCount() : 0;
    }

    @JavascriptInterface
    public void setSearchEngine(String engineName) {
        if (!isAuthorized("setSearchEngine", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            runOnUi(() -> ports.settings().setDefaultSearchEngine(engineName));
        }
    }

    @JavascriptInterface
    public String getDefaultSearchEngine() {
        if (!isAuthorized("getDefaultSearchEngine", BridgeSecurityPolicy.Category.LOCAL_UI)) return "Google";
        if (ports == null || ports.settings() == null || boundTabId != null) return "Google";
        BrowserPreferences bp = ports.settings().browserPreferences();
        return bp != null ? bp.searchEngine().name : "Google";
    }

    @JavascriptInterface
    public boolean getBrowserGesturesEnabled() {
        if (!isAuthorized("getBrowserGesturesEnabled", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        if (ports == null || ports.settings() == null || boundTabId != null) return false;
        BrowserPreferences bp = ports.settings().browserPreferences();
        return bp != null && bp.gesturesEnabled();
    }

    @JavascriptInterface
    public void setBrowserGesturesEnabled(boolean enabled) {
        if (!isAuthorized("setBrowserGesturesEnabled", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            BrowserPreferences bp = ports.settings().browserPreferences();
            if (bp != null) bp.setGesturesEnabled(enabled);
        }
    }

    @JavascriptInterface
    public boolean getBrowserReduceMotion() {
        if (!isAuthorized("getBrowserReduceMotion", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        if (ports == null || ports.settings() == null || boundTabId != null) return false;
        BrowserPreferences bp = ports.settings().browserPreferences();
        return bp != null && bp.reduceMotion();
    }

    @JavascriptInterface
    public void setBrowserReduceMotion(boolean enabled) {
        if (!isAuthorized("setBrowserReduceMotion", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            BrowserPreferences bp = ports.settings().browserPreferences();
            if (bp != null) bp.setReduceMotion(enabled);
        }
    }

    @JavascriptInterface
    public void openBrowserSettings() {
        if (!isAuthorized("openBrowserSettings", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            ports.settings().openBrowserSettings();
        }
    }

    @JavascriptInterface
    public void openBrowserDownloads() {
        if (!isAuthorized("openBrowserDownloads", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            ports.settings().openDownloadsManagerModal();
        }
    }

    @JavascriptInterface
    public void openBrowserTool(String tool) {
        if (!isAuthorized("openBrowserTool", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            ports.settings().openBrowserTool(tool);
        }
    }

    @JavascriptInterface
    public void backFromBrowserPanel() {
        if (!isAuthorized("backFromBrowserPanel", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null && boundTabId == null) {
            runOnUi(() -> ports.settings().backFromBrowserPanel());
        }
    }

    @JavascriptInterface
    public void exportCurrentTab(String format) {
        if (!isAuthorized("exportCurrentTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().exportCurrentTab(format));
        }
    }

    @JavascriptInterface
    public void exportConversation(String format) {
        if (!isAuthorized("exportConversation", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().exportCurrentTab(format));
        }
    }

    @JavascriptInterface
    public void exportCurrentDocument(String format) {
        if (!isAuthorized("exportCurrentDocument", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        exportCurrentTab(format);
    }

    @JavascriptInterface
    public void showExportOptions() {
        if (!isAuthorized("showExportOptions", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().showExportOptions());
        }
    }

    @JavascriptInterface
    public void onConversationExtracted(String jsonStr, String fmt) {
        if (!isAuthorized("onConversationExtracted", BridgeSecurityPolicy.Category.TRUSTED_AI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().onConversationExtracted(jsonStr, fmt));
        }
    }

    @JavascriptInterface
    public void setPageZoom(int zoomPercent) {
        if (!isAuthorized("setPageZoom", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setPageZoom(zoomPercent));
        }
    }

    @JavascriptInterface
    public int getPageZoom() {
        if (!isAuthorized("getPageZoom", BridgeSecurityPolicy.Category.LOCAL_UI)) return 100;
        return (ports != null && ports.settings() != null) ? ports.settings().getPageZoom() : 100;
    }

    @JavascriptInterface
    public void triggerVoiceSearch() {
        if (!isAuthorized("triggerVoiceSearch", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().triggerVoiceSearch());
        }
    }

    @JavascriptInterface
    public void playHaptic(String soundType) {
        if (!isAuthorized("playHaptic", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().playHaptic(soundType));
        }
    }

    @JavascriptInterface
    public void reloadTab(int tabId) {
        if (!isAuthorized("reloadTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().reloadTab(tabId));
        }
    }

    @JavascriptInterface
    public void reloadActiveTab() {
        if (!isAuthorized("reloadActiveTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().reloadActiveTab());
        }
    }

    @JavascriptInterface
    public void copyToClipboard(String text) {
        if (!isAuthorized("copyToClipboard", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.host() != null) {
            ports.host().copyToClipboard(text);
        }
    }

    @JavascriptInterface
    public void showToast(String msg) {
        if (!isAuthorized("showToast", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.host() != null) {
            ports.host().showToast(msg);
        }
    }

    @JavascriptInterface
    public void saveHubData(String key, String value) {
        if (!isAuthorized("saveHubData", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs != null && key != null) {
            flowPrefs.putString(key, value);
        }
    }

    @JavascriptInterface
    public String getHubData(String key, String defaultValue) {
        if (!isAuthorized("getHubData", BridgeSecurityPolicy.Category.LOCAL_UI)) return defaultValue;
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs != null && key != null) {
            return flowPrefs.getString(key, defaultValue);
        }
        return defaultValue;
    }

    // Pod Customization Bridge Methods
    @JavascriptInterface
    public void setPodShape(String shape) {
        if (!isAuthorized("setPodShape", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setPodShape(shape));
        }
    }

    @JavascriptInterface
    public void setPodScale(float scale) {
        if (!isAuthorized("setPodScale", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setPodScale(scale));
        }
    }

    @JavascriptInterface
    public void setPodColor(String hexColor) {
        if (!isAuthorized("setPodColor", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setPodColor(hexColor));
        }
    }

    @JavascriptInterface
    public void setPodOpacity(float opacity) {
        if (!isAuthorized("setPodOpacity", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setPodOpacity(opacity));
        }
    }

    @JavascriptInterface
    public String getThemeAccentColor() {
        if (!isAuthorized("getThemeAccentColor", BridgeSecurityPolicy.Category.LOCAL_UI)) return "#00C4FF";
        return (ports != null && ports.settings() != null) ? ports.settings().getPodStartColor() : "#00C4FF";
    }

    @JavascriptInterface
    public String getThemeSecondaryColor() {
        if (!isAuthorized("getThemeSecondaryColor", BridgeSecurityPolicy.Category.LOCAL_UI)) return "#0077B6";
        return (ports != null && ports.settings() != null) ? ports.settings().getPodEndColor() : "#0077B6";
    }

    @JavascriptInterface
    public String getPodSettingsJson() {
        if (!isAuthorized("getPodSettingsJson", BridgeSecurityPolicy.Category.LOCAL_UI)) return "{}";
        return (ports != null && ports.settings() != null) ? ports.settings().getPodSettingsJson() : "{}";
    }

    @JavascriptInterface
    public void toggleDebugRecording(boolean enable) {
        if (!isAuthorized("toggleDebugRecording", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> {
                if (enable) ports.settings().startDebugRecording();
                else ports.settings().stopAndSaveDebugLog();
            });
        }
    }

    @JavascriptInterface
    public boolean isDebugRecording() {
        if (!isAuthorized("isDebugRecording", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        return ports != null && ports.settings() != null && ports.settings().isDebugRecordingActive();
    }

    @JavascriptInterface
    public void toggleTabFavorite(int tabId) {
        if (!isAuthorized("toggleTabFavorite", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().toggleTabFavorite(tabId));
        }
    }

    @JavascriptInterface
    public void toggleTabMute(int tabId) {
        if (!isAuthorized("toggleTabMute", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().toggleTabMute(tabId));
        }
    }

    @JavascriptInterface
    public void updateTabDetails(int tabId, String nickname, String url, String targetCaskId) {
        if (!isAuthorized("updateTabDetails", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().updateTabDetails(tabId, nickname, url, targetCaskId));
        }
    }

    @JavascriptInterface
    public void updateTabDetails(int tabId, String nickname, String url) {
        if (!isAuthorized("updateTabDetails", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().updateTabDetails(tabId, nickname, url, null));
        }
    }

    @JavascriptInterface
    public void changeTabCask(int tabId, String targetCaskId) {
        if (!isAuthorized("changeTabCask", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().changeTabCask(tabId, targetCaskId));
        }
    }

    @JavascriptInterface
    public void restoreLastClosedTab() {
        if (!isAuthorized("restoreLastClosedTab", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().restoreLastClosedTab());
        }
    }

    @JavascriptInterface
    public boolean hasClosedTabsToUndo() {
        if (!isAuthorized("hasClosedTabsToUndo", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        return ports != null && ports.tabs() != null && ports.tabs().hasClosedTabsToUndo();
    }

    @JavascriptInterface
    public void reorderTabs(String newIdsJson) {
        if (!isAuthorized("reorderTabs", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().reorderTabs(newIdsJson));
        }
    }

    @JavascriptInterface
    public void convertAndLaunchTab(String promptContext) {
        if (!isAuthorized("convertAndLaunchTab", BridgeSecurityPolicy.Category.TRUSTED_AI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().exportCurrentTab("convert"));
        }
    }

    @JavascriptInterface
    public void setWidgetScale(String type, double scale) {
        if (!isAuthorized("setWidgetScale", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setWidgetScale(type, (float) scale));
        }
    }

    @JavascriptInterface
    public void updateFloatingTheme(String startHex, String endHex, String shape) {
        if (!isAuthorized("updateFloatingTheme", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().applyFloatingTheme(startHex, endHex, shape));
        }
    }

    @JavascriptInterface
    public void updateYouTubeState(boolean isPlaying, boolean isMuted) {
        if (!isAuthorized("updateYouTubeState", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().updateYouTubeLiveState(isPlaying, isMuted, boundTabId));
        }
    }

    @JavascriptInterface
    public void togglePlayYouTube() {
        if (!isAuthorized("togglePlayYouTube", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().togglePlayYouTube());
        }
    }

    @JavascriptInterface
    public void toggleFullscreenYouTube() {
        if (!isAuthorized("toggleFullscreenYouTube", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().toggleFullscreenYouTube());
        }
    }

    @JavascriptInterface
    public void showPlayerControls() {
        if (!isAuthorized("showPlayerControls", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().showYouTubePlayerControls());
        }
    }

    @JavascriptInterface
    public void showYouTubeSettingsMenu() {
        if (!isAuthorized("showYouTubeSettingsMenu", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().showYouTubeSettingsMenu());
        }
    }

    @JavascriptInterface
    public void updateYouTubeTime(double currentTime, double duration) {
        if (!isAuthorized("updateYouTubeTime", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().updateYouTubeTimeLive(boundTabId, currentTime, duration));
        }
    }

    @JavascriptInterface
    public void updateTabYouTubeTime(int tabId, double currentTime, double duration) {
        if (!isAuthorized("updateTabYouTubeTime", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            Integer effectiveId = (tabId > 0) ? tabId : boundTabId;
            runOnUi(() -> ports.media().updateYouTubeTimeLive(effectiveId, currentTime, duration));
        }
    }

    @JavascriptInterface
    public void updateTabYouTubeState(int tabId, boolean isPlaying, boolean isMuted) {
        if (!isAuthorized("updateTabYouTubeState", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            Integer effectiveId = (tabId > 0) ? tabId : boundTabId;
            runOnUi(() -> ports.media().updateYouTubeLiveState(isPlaying, isMuted, effectiveId));
        }
    }

    @JavascriptInterface
    public void onYouTubeVideoEnded(int tabId) {
        if (!isAuthorized("onYouTubeVideoEnded", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            Integer effectiveId = (tabId > 0) ? tabId : boundTabId;
            runOnUi(() -> ports.media().handleYouTubeVideoEnded(effectiveId));
        }
    }

    @JavascriptInterface
    public void toggleMuteYouTube() {
        if (!isAuthorized("toggleMuteYouTube", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().toggleMuteYouTube());
        }
    }

    @JavascriptInterface
    public void seekYouTube(double seconds) {
        if (!isAuthorized("seekYouTube", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().seekYouTube(seconds));
        }
    }

    @JavascriptInterface
    public void setYouTubeSpeed(double speed) {
        if (!isAuthorized("setYouTubeSpeed", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().setYouTubeSpeed(speed));
        }
    }

    @JavascriptInterface
    public void setYouTubeQuality(String quality) {
        if (!isAuthorized("setYouTubeQuality", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().setYouTubeQuality(quality));
        }
    }

    @JavascriptInterface
    public void toggleFloatingYouTubeRemote(boolean show) {
        if (!isAuthorized("toggleFloatingYouTubeRemote", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().toggleFloatingYouTubeRemote(show));
        }
    }

    @JavascriptInterface
    public void toggleGoogleSearchDock(boolean show) {
        if (!isAuthorized("toggleGoogleSearchDock", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().toggleGoogleSearchDock(show));
        }
    }

    @JavascriptInterface
    public void setGoogleDockAutoCollapse(boolean enabled) {
        if (!isAuthorized("setGoogleDockAutoCollapse", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setGoogleDockAutoCollapse(enabled));
        }
    }

    @JavascriptInterface
    public void setYtRemoteAutoCollapse(boolean enabled) {
        if (!isAuthorized("setYtRemoteAutoCollapse", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setYtRemoteAutoCollapse(enabled));
        }
    }

    @JavascriptInterface
    public void setChatgptDockAutoCollapse(boolean enabled) {
        if (!isAuthorized("setChatgptDockAutoCollapse", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setChatgptDockAutoCollapse(enabled));
        }
    }

    @JavascriptInterface
    public void setGeminiDockAutoCollapse(boolean enabled) {
        if (!isAuthorized("setGeminiDockAutoCollapse", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setGeminiDockAutoCollapse(enabled));
        }
    }

    @JavascriptInterface
    public void toggleGeminiDock(boolean show) {
        if (!isAuthorized("toggleGeminiDock", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().toggleGeminiDock(show));
        }
    }

    @JavascriptInterface
    public void downloadFile(String fileName, String content, String mimeType) {
        if (!isAuthorized("downloadFile", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().downloadFile(fileName, content, mimeType));
        }
    }

    @JavascriptInterface
    public void printHtml(String jobName, String htmlContent) {
        if (!isAuthorized("printHtml", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().printHtml(jobName, htmlContent));
        }
    }

    @JavascriptInterface
    public void printPage() {
        if (!isAuthorized("printPage", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().printPage());
        }
    }

    @JavascriptInterface
    public void checkForAppUpdates(boolean isManual) {
        if (!isAuthorized("checkForAppUpdates", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            ports.settings().checkForAppUpdates(isManual);
        }
    }

    @JavascriptInterface
    public void downloadAndInstallUpdate(String apkUrl, String apkFileName) {
        if (!isAuthorized("downloadAndInstallUpdate", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            ports.settings().downloadAndInstallUpdate(apkUrl, apkFileName);
        }
    }

    // ==========================================
    // CASPIAN CASKS (MULTI-ACCOUNT CONTAINERS)
    // ==========================================

    @JavascriptInterface
    public String getCaspianCasks() {
        if (!isAuthorized("getCaspianCasks", BridgeSecurityPolicy.Category.LOCAL_UI)) {
            return "{\"activeCaskId\":\"cask_caspian\",\"casks\":[]}";
        }
        if (ports != null && ports.tabs() != null) {
            return ports.tabs().getCaspianCasksJson();
        }
        return "{\"activeCaskId\":\"cask_caspian\",\"casks\":[]}";
    }

    @JavascriptInterface
    public String getCaspianCasksJson() {
        if (!isAuthorized("getCaspianCasksJson", BridgeSecurityPolicy.Category.LOCAL_UI)) {
            return "{\"activeCaskId\":\"cask_caspian\",\"casks\":[]}";
        }
        return getCaspianCasks();
    }

    @JavascriptInterface
    public boolean selectCaspianCask(String caskId) {
        if (!isAuthorized("selectCaspianCask", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        return switchCaspianCask(caskId);
    }

    @JavascriptInterface
    public boolean switchCaspianCask(String caskId) {
        if (!isAuthorized("switchCaspianCask", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        return ports != null && ports.tabs() != null && ports.tabs().switchCaspianCask(caskId);
    }

    @JavascriptInterface
    public boolean createCaspianCask(String name, String icon, String colorHex) {
        if (!isAuthorized("createCaspianCask", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        return ports != null && ports.tabs() != null && ports.tabs().createCaspianCask(name, icon, colorHex);
    }

    @JavascriptInterface
    public boolean deleteCaspianCask(String caskId) {
        if (!isAuthorized("deleteCaspianCask", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        return ports != null && ports.tabs() != null && ports.tabs().deleteCaspianCask(caskId);
    }

    @JavascriptInterface
    public boolean renameCaspianCask(String caskId, String newName, String newIcon, String newColor) {
        if (!isAuthorized("renameCaspianCask", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        return ports != null && ports.tabs() != null && ports.tabs().renameCaspianCask(caskId, newName, newIcon, newColor);
    }

    @JavascriptInterface
    public void openControlCasksModal() {
        if (!isAuthorized("openControlCasksModal", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports == null || ports.settings() == null) return;
        runOnUi(() -> {
            ports.settings().openControlSheet();
            if (ports.host() != null) {
                ports.host().evaluateControlSheetJs(
                        "if(typeof window.openControlCasksModal === 'function') window.openControlCasksModal();");
            }
        });
    }

    // ==========================================
    // PDF STUDY READER BRIDGE
    // ==========================================

    @JavascriptInterface
    public void askAiFromPdf(String text, String targetService) {
        if (!isAuthorized("askAiFromPdf", BridgeSecurityPolicy.Category.PDF_VIEWER)) return;
        if (ports == null || ports.export() == null || text == null || text.trim().isEmpty()) return;
        runOnUi(() -> ports.export().handleAskAiFromPdf(text.trim(), targetService));
    }

    @JavascriptInterface
    public void askAiFromPdfWithImage(String text, String base64Image, String targetService) {
        if (!isAuthorized("askAiFromPdfWithImage", BridgeSecurityPolicy.Category.PDF_VIEWER)) return;
        if (ports == null || ports.export() == null) return;
        runOnUi(() -> ports.export().handleAskAiFromPdfWithImage(text, base64Image, targetService));
    }

    @JavascriptInterface
    public void launchGoogleLensWithBase64(String base64Image) {
        if (!isAuthorized("launchGoogleLensWithBase64", BridgeSecurityPolicy.Category.PDF_VIEWER)) return;
        if (ports == null || ports.export() == null || base64Image == null) return;
        runOnUi(() -> ports.export().launchGoogleLensWithBase64(base64Image));
    }

    @JavascriptInterface
    public void copyImageToClipboard(String base64Image) {
        if (!isAuthorized("copyImageToClipboard", BridgeSecurityPolicy.Category.PDF_VIEWER)) return;
        if (ports == null || ports.export() == null || base64Image == null) return;
        runOnUi(() -> ports.export().copyImageToClipboard(base64Image));
    }

    @JavascriptInterface
    public void triggerCaspianWhirlpool() {
        if (!isAuthorized("triggerCaspianWhirlpool", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().startCaspianWhirlpool());
        }
    }

    @JavascriptInterface
    public String getPdfBase64(String path) {
        if (!isAuthorized("getPdfBase64", BridgeSecurityPolicy.Category.PDF_VIEWER)) {
            return "";
        }
        if (!OriginVerifier.isSafePdfPath(path)) {
            return "";
        }
        return (ports != null && ports.export() != null) ? ports.export().getPdfBase64(path) : "";
    }

    // ==========================================
    // CASPIAN DOWNLOAD MANAGER INTERFACE
    // ==========================================

    @JavascriptInterface
    public void startDownload(String url, String userAgent, String contentDisposition, String mimeType) {
        if (!isAuthorized("startDownload", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            runOnUi(() -> ports.export().startDownload(url, userAgent, contentDisposition, mimeType));
        }
    }

    @JavascriptInterface
    public void pauseDownload(String downloadId) {
        if (!isAuthorized("pauseDownload", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null && downloadId != null) {
            ports.export().pauseDownload(downloadId);
        }
    }

    @JavascriptInterface
    public void resumeDownload(String downloadId) {
        if (!isAuthorized("resumeDownload", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null && downloadId != null) {
            ports.export().resumeDownload(downloadId);
        }
    }

    @JavascriptInterface
    public void cancelDownload(String downloadId) {
        if (!isAuthorized("cancelDownload", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null && downloadId != null) {
            ports.export().cancelDownload(downloadId);
        }
    }

    @JavascriptInterface
    public boolean openDownloadedFile(String downloadId) {
        if (!isAuthorized("openDownloadedFile", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        if (ports == null || ports.export() == null || downloadId == null) return false;
        return ports.export().openDownloadedFile(downloadId);
    }

    @JavascriptInterface
    public boolean shareDownloadedFile(String downloadId) {
        if (!isAuthorized("shareDownloadedFile", BridgeSecurityPolicy.Category.LOCAL_UI)) return false;
        if (ports == null || ports.export() == null || downloadId == null) return false;
        return ports.export().shareDownloadedFile(downloadId);
    }

    @JavascriptInterface
    public void deleteDownload(String downloadId, boolean deleteFile) {
        if (!isAuthorized("deleteDownload", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null && downloadId != null) {
            ports.export().deleteDownload(downloadId, deleteFile);
        }
    }

    @JavascriptInterface
    public void clearCompletedDownloads() {
        if (!isAuthorized("clearCompletedDownloads", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            ports.export().clearCompletedDownloads();
        }
    }

    @JavascriptInterface
    public String getDownloadsJson() {
        if (!isAuthorized("getDownloadsJson", BridgeSecurityPolicy.Category.LOCAL_UI)) return "[]";
        return (ports != null && ports.export() != null) ? ports.export().getDownloadsJson() : "[]";
    }

    @JavascriptInterface
    public void openDownloadsFolder() {
        if (!isAuthorized("openDownloadsFolder", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            ports.export().openDownloadsFolder();
        }
    }

    @JavascriptInterface
    public void saveBlobChunk(String downloadId, String filename, String mimeType, String base64Data, boolean isLast) {
        if (!isAuthorized("saveBlobChunk", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.export() != null) {
            ports.export().saveBlobChunk(downloadId, filename, mimeType, base64Data, isLast);
        }
    }

    @JavascriptInterface
    public void hideDownloadsManagerModal() {
        if (!isAuthorized("hideDownloadsManagerModal", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().hideDownloadsManagerModal());
        }
    }

    @JavascriptInterface
    public String getWhisperModelStatus(String tier) {
        if (!isAuthorized("getWhisperModelStatus", BridgeSecurityPolicy.Category.LOCAL_UI)) return "NOT_DOWNLOADED";
        return (ports != null && ports.media() != null) ? ports.media().getWhisperModelStatus(tier) : "NOT_DOWNLOADED";
    }

    @JavascriptInterface
    public long getWhisperModelSize(String tier) {
        if (!isAuthorized("getWhisperModelSize", BridgeSecurityPolicy.Category.LOCAL_UI)) return 0L;
        return (ports != null && ports.media() != null) ? ports.media().getWhisperModelSize(tier) : 0L;
    }

    @JavascriptInterface
    public void downloadWhisperModel(String tier) {
        if (!isAuthorized("downloadWhisperModel", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().downloadWhisperModel(tier));
        }
    }

    @JavascriptInterface
    public void deleteWhisperModel(String tier) {
        if (!isAuthorized("deleteWhisperModel", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().deleteWhisperModel(tier));
        }
    }

    @JavascriptInterface
    public void setOmniboxPosition(String position) {
        if (!isAuthorized("setOmniboxPosition", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setOmniboxPosition(position));
        }
    }

    @JavascriptInterface
    public String getOmniboxPosition() {
        if (!isAuthorized("getOmniboxPosition", BridgeSecurityPolicy.Category.LOCAL_UI)) return "top";
        return (ports != null && ports.settings() != null) ? ports.settings().getOmniboxPosition() : "top";
    }

    @JavascriptInterface
    public void setOmniboxMenuStyle(String style) {
        if (!isAuthorized("setOmniboxMenuStyle", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setOmniboxMenuStyle(style));
        }
    }

    @JavascriptInterface
    public String getOmniboxMenuStyle() {
        if (!isAuthorized("getOmniboxMenuStyle", BridgeSecurityPolicy.Category.LOCAL_UI)) return "grid";
        return (ports != null && ports.settings() != null) ? ports.settings().getOmniboxMenuStyle() : "grid";
    }

    @JavascriptInterface
    public void setTabSwitcherViewStyle(String style) {
        if (!isAuthorized("setTabSwitcherViewStyle", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setTabSwitcherViewStyle(style));
        }
    }

    @JavascriptInterface
    public String getTabSwitcherViewStyle() {
        if (!isAuthorized("getTabSwitcherViewStyle", BridgeSecurityPolicy.Category.LOCAL_UI)) return "normal";
        return (ports != null && ports.settings() != null) ? ports.settings().getTabSwitcherViewStyle() : "normal";
    }

    @JavascriptInterface
    public void setOmniboxScrollMode(String mode) {
        if (!isAuthorized("setOmniboxScrollMode", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setOmniboxScrollMode(mode));
        }
    }

    @JavascriptInterface
    public String getOmniboxScrollMode() {
        if (!isAuthorized("getOmniboxScrollMode", BridgeSecurityPolicy.Category.LOCAL_UI)) return "applepie";
        return (ports != null && ports.settings() != null) ? ports.settings().getOmniboxScrollMode() : "applepie";
    }

    @JavascriptInterface
    public void setTabStripEnabled(boolean enabled) {
        if (!isAuthorized("setTabStripEnabled", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setTabStripEnabled(enabled));
        }
    }

    @JavascriptInterface
    public boolean isTabStripEnabled() {
        if (!isAuthorized("isTabStripEnabled", BridgeSecurityPolicy.Category.LOCAL_UI)) return true;
        return ports == null || ports.settings() == null || ports.settings().isTabStripEnabled();
    }

    @JavascriptInterface
    public void setInterfaceDensity(String density) {
        if (!isAuthorized("setInterfaceDensity", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().setInterfaceDensity(density));
        }
    }

    @JavascriptInterface
    public String getInterfaceDensity() {
        if (!isAuthorized("getInterfaceDensity", BridgeSecurityPolicy.Category.LOCAL_UI)) return "default";
        return (ports != null && ports.settings() != null) ? ports.settings().getInterfaceDensity() : "default";
    }

    @JavascriptInterface
    public void showBrowserActionGrid() {
        if (!isAuthorized("showBrowserActionGrid", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().showBrowserActionGrid());
        }
    }

    @JavascriptInterface
    public void resetCardGridLayout() {
        if (!isAuthorized("resetCardGridLayout", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().resetCardGridLayout());
        }
    }

    @JavascriptInterface
    public void showBrowserActionList() {
        if (!isAuthorized("showBrowserActionList", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.settings() != null) {
            runOnUi(() -> ports.settings().showBrowserMenuList());
        }
    }

    // ==========================================
    // CASPIAN HUB WALLPAPER INTERFACE
    // ==========================================

    @JavascriptInterface
    public void pickWallpaperFromGallery() {
        if (!isAuthorized("pickWallpaperFromGallery", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        if (ports != null && ports.tabs() != null) {
            runOnUi(() -> ports.tabs().pickWallpaperFromGallery());
        }
    }

    @JavascriptInterface
    public String getSavedWallpaper() {
        if (!isAuthorized("getSavedWallpaper", BridgeSecurityPolicy.Category.LOCAL_UI)) return "";
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs == null) return "";
        return flowPrefs.getString("caspian_hub_wallpaper", "");
    }

    @JavascriptInterface
    public void saveWallpaper(String base64Data) {
        if (!isAuthorized("saveWallpaper", BridgeSecurityPolicy.Category.LOCAL_UI)) return;
        FlowPreferences flowPrefs = prefs();
        if (flowPrefs != null) {
            flowPrefs.putString("caspian_hub_wallpaper", base64Data != null ? base64Data : "");
        }
    }

    @JavascriptInterface
    public void onScrobbyPlayerState(String stateJson) {
        if (!isAuthorized("onScrobbyPlayerState", BridgeSecurityPolicy.Category.TRUSTED_MEDIA)) return;
        if (ports != null && ports.media() != null) {
            runOnUi(() -> ports.media().handleScrobbyPlayerState(stateJson));
        }
    }
}
