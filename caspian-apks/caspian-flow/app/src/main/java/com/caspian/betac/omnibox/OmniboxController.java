package com.caspian.betac.omnibox;

import com.caspian.betac.AICommandRouter;
import com.caspian.betac.BookmarkManager.BookmarkItem;
import com.caspian.betac.HistoryManager.HistoryEntry;
import com.caspian.betac.browser.BrowserGestures;
import com.caspian.betac.browser.BrowserPreferences;
import com.caspian.betac.prefs.KeyValueStore;
import com.caspian.betac.security.OriginVerifier;
import com.caspian.betac.tabs.TabState;
import com.caspian.betac.tabs.TabSwitcherController.TabItem;

import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Coordinates omnibox search-engine state, URL normalization and routing,
 * suggestion ranking/deduplication, and address-bar swipe/gesture triggers.
 */
public class OmniboxController {

    public static final String SEARCH_ENGINE_PREF_KEY = "default_search_engine";

    public static final class SuggestionItem {
        public final String title;
        public final String url;
        public final String source; // "clipboard", "bookmark", "history"

        public SuggestionItem(String title, String url, String source) {
            this.title = title != null ? title : "";
            this.url = url != null ? url : "";
            this.source = source != null ? source : "history";
        }
    }

    public interface Host {
        List<TabItem> getTabs();
        TabItem getActiveOrDominantTab();
        String getActiveCaskId();
        void changeTabCask(int tabId, String targetCaskId);
        void loadRouteInTab(TabItem tab, AICommandRouter.RouteResult route);
        void openNewTabForRoute(AICommandRouter.RouteResult route, String caskId);
        void collapseOrbAfterNavigation(TabItem tab);
        void switchToTabWithAnimation(int tabId, int direction);
        void openTabGrid();
        void onApplePieOrbSwipeDown(boolean compact);
        boolean isGesturesEnabled();
        String getOmniboxPosition();
        boolean isApplePieMode();
    }

    private final Host host;
    private final KeyValueStore store;
    private AICommandRouter.SearchEngine currentSearchEngine;

    public OmniboxController(Host host, KeyValueStore store) {
        if (host == null) throw new IllegalArgumentException("host must not be null");
        this.host = host;
        this.store = store;
        if (store != null) {
            this.currentSearchEngine = BrowserPreferences.searchEngine(
                    store.getString(SEARCH_ENGINE_PREF_KEY, AICommandRouter.SearchEngine.GOOGLE.name)
            );
        } else {
            this.currentSearchEngine = AICommandRouter.SearchEngine.GOOGLE;
        }
    }

    public AICommandRouter.SearchEngine getSearchEngine() {
        return currentSearchEngine;
    }

    public void setDefaultSearchEngine(String name) {
        currentSearchEngine = BrowserPreferences.searchEngine(name);
        if (store != null) {
            store.putString(SEARCH_ENGINE_PREF_KEY, currentSearchEngine.name);
        }
    }

    public AICommandRouter.SearchEngine cycleSearchEngine() {
        if (currentSearchEngine == AICommandRouter.SearchEngine.GOOGLE) {
            currentSearchEngine = AICommandRouter.SearchEngine.DUCKDUCKGO;
        } else if (currentSearchEngine == AICommandRouter.SearchEngine.DUCKDUCKGO) {
            currentSearchEngine = AICommandRouter.SearchEngine.BRAVE;
        } else if (currentSearchEngine == AICommandRouter.SearchEngine.BRAVE) {
            currentSearchEngine = AICommandRouter.SearchEngine.BING;
        } else {
            currentSearchEngine = AICommandRouter.SearchEngine.GOOGLE;
        }
        if (store != null) {
            store.putString(SEARCH_ENGINE_PREF_KEY, currentSearchEngine.name);
        }
        return currentSearchEngine;
    }

    public String buildSearchUrl(String query) {
        String safe = query == null ? "" : query;
        try {
            return currentSearchEngine.searchUrl + URLEncoder.encode(safe, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return currentSearchEngine.searchUrl + safe;
        }
    }

    public AICommandRouter.RouteResult resolveInput(String rawInput) {
        return AICommandRouter.resolve(rawInput, currentSearchEngine);
    }

    public boolean submitInput(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            return false;
        }
        AICommandRouter.RouteResult route = resolveInput(rawInput);
        TabItem currentTab = host.getActiveOrDominantTab();
        String activeCask = host.getActiveCaskId();
        if (currentTab != null) {
            if (activeCask != null && !activeCask.equals(currentTab.caskId)) {
                host.changeTabCask(currentTab.id, activeCask);
            }
            host.loadRouteInTab(currentTab, route);
        } else {
            host.openNewTabForRoute(route, activeCask);
        }
        if (host.isApplePieMode()) {
            host.collapseOrbAfterNavigation(currentTab);
        }
        return true;
    }

    public static String cleanDisplayUrl(String url) {
        if (url == null) return "";
        if (OriginVerifier.LAUNCH_HUB_URL.equalsIgnoreCase(url)) return "caspian://hub";
        try {
            URI uri = URI.create(url.trim());
            String host = uri.getHost();
            if (host != null && !host.isEmpty()) {
                if (host.startsWith("www.")) host = host.substring(4);
                String path = uri.getRawPath();
                return host + (path != null && !path.isEmpty() && !"/".equals(path) ? path : "");
            }
        } catch (Exception ignored) {}
        return url;
    }

    public static String formatEditableUrl(String webViewUrl, String fallbackTabUrl) {
        String fullUrl = (webViewUrl != null && !webViewUrl.isEmpty())
                ? webViewUrl
                : (fallbackTabUrl != null ? fallbackTabUrl : "");
        if (OriginVerifier.LAUNCH_HUB_URL.equalsIgnoreCase(fullUrl)) {
            return "caspian://hub";
        }
        return fullUrl;
    }

    public static String extractQueryFromUrl(String url) {
        if (url == null || url.trim().isEmpty()) return "";
        try {
            URI uri = URI.create(url.trim());
            String rawQuery = uri.getRawQuery();
            if (rawQuery == null || rawQuery.isEmpty()) return "";
            for (String pair : rawQuery.split("&")) {
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8.name());
                    if ("q".equals(key)) {
                        String val = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8.name());
                        return val != null ? val : "";
                    }
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    /**
     * Merges clipboard link, bookmarks, and browsing history into a deduplicated, ranked
     * suggestion list for the omnibox dropdown.
     */
    public List<SuggestionItem> buildSuggestions(
            String query,
            String clipboardText,
            List<BookmarkItem> bookmarks,
            List<HistoryEntry> history,
            int maxResults
    ) {
        int cap = Math.max(0, maxResults);
        List<SuggestionItem> results = new ArrayList<>();
        if (cap == 0) return results;

        String cleanQuery = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        Set<String> seenUrls = new LinkedHashSet<>();

        if (clipboardText != null) {
            String clip = clipboardText.trim();
            if (isHttpUrl(clip) && (cleanQuery.isEmpty() || clip.toLowerCase(Locale.ROOT).contains(cleanQuery))) {
                seenUrls.add(normalizeUrlKey(clip));
                results.add(new SuggestionItem("Link in clipboard", clip, "clipboard"));
            }
        }

        List<SuggestionItem> prefixMatches = new ArrayList<>();
        List<SuggestionItem> containsMatches = new ArrayList<>();

        if (bookmarks != null) {
            for (BookmarkItem bm : bookmarks) {
                if (bm == null || bm.url == null || bm.url.trim().isEmpty()) continue;
                classifyCandidate(bm.title, bm.url.trim(), "bookmark", cleanQuery, seenUrls, prefixMatches, containsMatches);
            }
        }
        if (history != null) {
            for (HistoryEntry entry : history) {
                if (entry == null || entry.url == null || entry.url.trim().isEmpty()) continue;
                classifyCandidate(entry.title, entry.url.trim(), "history", cleanQuery, seenUrls, prefixMatches, containsMatches);
            }
        }

        for (SuggestionItem item : prefixMatches) {
            if (results.size() >= cap) break;
            results.add(item);
        }
        for (SuggestionItem item : containsMatches) {
            if (results.size() >= cap) break;
            results.add(item);
        }
        return results;
    }

    private static void classifyCandidate(
            String title,
            String url,
            String source,
            String cleanQuery,
            Set<String> seenUrls,
            List<SuggestionItem> prefixMatches,
            List<SuggestionItem> containsMatches
    ) {
        String key = normalizeUrlKey(url);
        if (seenUrls.contains(key)) return;

        String lowerTitle = title != null ? title.toLowerCase(Locale.ROOT) : "";
        String lowerUrl = url.toLowerCase(Locale.ROOT);
        String cleanHostPath = cleanDisplayUrl(url).toLowerCase(Locale.ROOT);

        if (cleanQuery.isEmpty()) {
            seenUrls.add(key);
            prefixMatches.add(new SuggestionItem(title, url, source));
            return;
        }
        if (cleanHostPath.startsWith(cleanQuery) || lowerTitle.startsWith(cleanQuery)) {
            seenUrls.add(key);
            prefixMatches.add(new SuggestionItem(title, url, source));
        } else if (lowerUrl.contains(cleanQuery) || lowerTitle.contains(cleanQuery)) {
            seenUrls.add(key);
            containsMatches.add(new SuggestionItem(title, url, source));
        }
    }

    private static boolean isHttpUrl(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return (lower.startsWith("https://") || lower.startsWith("http://")) && !text.contains(" ");
    }

    private static String normalizeUrlKey(String url) {
        String trimmed = url.trim();
        while (trimmed.endsWith("/") && trimmed.length() > 1) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    public boolean handleBarSwipe(BrowserGestures.Swipe swipe, boolean compact) {
        if (swipe == null || !host.isGesturesEnabled()) {
            return false;
        }
        if (swipe == BrowserGestures.Swipe.LEFT || swipe == BrowserGestures.Swipe.RIGHT) {
            return switchToAdjacentTab(swipe == BrowserGestures.Swipe.LEFT ? 1 : -1);
        }
        BrowserGestures.Swipe towardPage = "bottom".equals(host.getOmniboxPosition())
                ? BrowserGestures.Swipe.UP
                : BrowserGestures.Swipe.DOWN;
        if (swipe == towardPage) {
            host.openTabGrid();
            return true;
        }
        if (swipe == BrowserGestures.Swipe.DOWN && host.isApplePieMode()) {
            host.onApplePieOrbSwipeDown(compact);
            return true;
        }
        return false;
    }

    public boolean switchToAdjacentTab(int direction) {
        TabItem current = host.getActiveOrDominantTab();
        List<TabItem> tabs = host.getTabs();
        if (current == null || tabs == null || tabs.size() <= 1) {
            return false;
        }
        int index = tabs.indexOf(current);
        if (index < 0) {
            return false;
        }
        String currentAccountSpace = TabState.accountSpaceId(current.caskId);
        for (int offset = 1; offset < tabs.size(); offset++) {
            TabItem candidate = tabs.get(Math.floorMod(index + offset * direction, tabs.size()));
            if (candidate == null) continue;
            if (candidate.isIncognito != current.isIncognito
                    || !TabState.accountSpaceId(candidate.caskId).equals(currentAccountSpace)) {
                continue;
            }
            host.switchToTabWithAnimation(candidate.id, direction);
            return true;
        }
        return false;
    }
}
