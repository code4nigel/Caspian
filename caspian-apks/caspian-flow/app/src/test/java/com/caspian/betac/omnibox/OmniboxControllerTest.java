package com.caspian.betac.omnibox;

import com.caspian.betac.AICommandRouter;
import com.caspian.betac.BookmarkManager.BookmarkItem;
import com.caspian.betac.HistoryManager.HistoryEntry;
import com.caspian.betac.browser.BrowserGestures;
import com.caspian.betac.omnibox.OmniboxController.SuggestionItem;
import com.caspian.betac.prefs.KeyValueStore;
import com.caspian.betac.security.OriginVerifier;
import com.caspian.betac.tabs.TabSwitcherController.TabItem;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class OmniboxControllerTest {

    private FakeHost host;
    private KeyValueStore.InMemoryKeyValueStore store;
    private OmniboxController controller;

    private static final class FakeHost implements OmniboxController.Host {
        final List<TabItem> tabs = new ArrayList<>();
        TabItem activeTab = null;
        String activeCaskId = "cask_caspian";
        boolean gesturesEnabled = true;
        String omniboxPosition = "top";
        boolean applePieMode = false;
        boolean tabGridOpened = false;
        Boolean orbSwipeCompact = null;
        int lastSwitchedTabId = -1;
        int lastSwitchDirection = 0;
        AICommandRouter.RouteResult lastLoadedRoute = null;
        AICommandRouter.RouteResult lastNewTabRoute = null;
        boolean collapsedOrb = false;

        @Override public List<TabItem> getTabs() { return tabs; }
        @Override public TabItem getActiveOrDominantTab() { return activeTab; }
        @Override public String getActiveCaskId() { return activeCaskId; }
        @Override public void changeTabCask(int tabId, String targetCaskId) {
            for (TabItem t : tabs) if (t.id == tabId) t.caskId = targetCaskId;
        }
        @Override public void loadRouteInTab(TabItem tab, AICommandRouter.RouteResult route) { lastLoadedRoute = route; }
        @Override public void openNewTabForRoute(AICommandRouter.RouteResult route, String caskId) { lastNewTabRoute = route; }
        @Override public void collapseOrbAfterNavigation(TabItem tab) { collapsedOrb = true; }
        @Override public void switchToTabWithAnimation(int tabId, int direction) {
            lastSwitchedTabId = tabId;
            lastSwitchDirection = direction;
            for (TabItem t : tabs) if (t.id == tabId) activeTab = t;
        }
        @Override public void openTabGrid() { tabGridOpened = true; }
        @Override public void onApplePieOrbSwipeDown(boolean compact) { orbSwipeCompact = compact; }
        @Override public boolean isGesturesEnabled() { return gesturesEnabled; }
        @Override public String getOmniboxPosition() { return omniboxPosition; }
        @Override public boolean isApplePieMode() { return applePieMode; }
    }

    @Before
    public void setUp() {
        host = new FakeHost();
        store = new KeyValueStore.InMemoryKeyValueStore();
        controller = new OmniboxController(host, store);
    }

    @Test
    public void normalizesUrlsAndExtractsSearchQueries() {
        assertEquals("caspian://hub", OmniboxController.cleanDisplayUrl(OriginVerifier.LAUNCH_HUB_URL));
        assertEquals("github.com/openai/evals", OmniboxController.cleanDisplayUrl("https://www.github.com/openai/evals"));
        assertEquals("example.org", OmniboxController.cleanDisplayUrl("https://www.example.org/"));
        assertEquals("caspian://hub", OmniboxController.formatEditableUrl(OriginVerifier.LAUNCH_HUB_URL, null));
        assertEquals("caspian flow", OmniboxController.extractQueryFromUrl("https://www.google.com/search?q=caspian+flow&hl=en"));
    }

    @Test
    public void cyclesAndPersistsSearchEnginesAndRoutesSubmission() {
        assertEquals(AICommandRouter.SearchEngine.GOOGLE, controller.getSearchEngine());
        assertEquals(AICommandRouter.SearchEngine.DUCKDUCKGO, controller.cycleSearchEngine());
        assertEquals(AICommandRouter.SearchEngine.BRAVE, controller.cycleSearchEngine());
        assertEquals(AICommandRouter.SearchEngine.BING, controller.cycleSearchEngine());
        assertEquals(AICommandRouter.SearchEngine.GOOGLE, controller.cycleSearchEngine());

        controller.setDefaultSearchEngine("Brave");
        assertEquals(AICommandRouter.SearchEngine.BRAVE, controller.getSearchEngine());
        assertEquals("Brave", store.getString(OmniboxController.SEARCH_ENGINE_PREF_KEY, ""));
        assertTrue(controller.buildSearchUrl("android springs").startsWith("https://search.brave.com/search?q=android+springs"));

        TabItem tab = new TabItem(1, "Hub", OriginVerifier.LAUNCH_HUB_URL, "hub", null, false);
        host.tabs.add(tab);
        host.activeTab = tab;
        host.applePieMode = true;

        assertTrue(controller.submitInput("@gpt summarize"));
        assertNotNull(host.lastLoadedRoute);
        assertEquals("chatgpt", host.lastLoadedRoute.service);
        assertEquals("summarize", host.lastLoadedRoute.promptPayload);
        assertTrue(host.collapsedOrb);
    }

    @Test
    public void deduplicatesAndRanksSuggestionsFromClipboardBookmarksAndHistory() {
        List<BookmarkItem> bookmarks = Arrays.asList(
                new BookmarkItem("1", "GitHub Home", "https://github.com", "DEV", 1L, true, ""),
                new BookmarkItem("2", "Android Docs", "https://developer.android.com", "DEV", 2L, false, "")
        );
        List<HistoryEntry> history = Arrays.asList(
                new HistoryEntry(10L, "GitHub Duplicate", "https://github.com/", 100L),
                new HistoryEntry(11L, "My GitHub Profile", "https://gist.github.com/user", 90L)
        );

        List<SuggestionItem> suggestions = controller.buildSuggestions(
                "git",
                "https://git-scm.com/docs",
                bookmarks,
                history,
                5
        );

        assertEquals(3, suggestions.size());
        assertEquals("clipboard", suggestions.get(0).source);
        assertEquals("https://git-scm.com/docs", suggestions.get(0).url);
        assertEquals("bookmark", suggestions.get(1).source);
        assertEquals("https://github.com", suggestions.get(1).url);
        assertEquals("history", suggestions.get(2).source);
        assertEquals("https://gist.github.com/user", suggestions.get(2).url);
    }

    @Test
    public void handlesSwipeGesturesAcrossSameAccountSpaceOnly() {
        TabItem t1 = new TabItem(1, "A", "https://a.com", "web", null, false);
        TabItem t2Incognito = new TabItem(2, "Incognito", "https://b.com", "web", null, true);
        TabItem t3OtherCask = new TabItem(3, "Work", "https://c.com", "web", null, false);
        t3OtherCask.caskId = "cask_pacific";
        TabItem t4SameSpace = new TabItem(4, "D", "https://d.com", "web", null, false);

        host.tabs.addAll(Arrays.asList(t1, t2Incognito, t3OtherCask, t4SameSpace));
        host.activeTab = t1;

        assertTrue(controller.handleBarSwipe(BrowserGestures.Swipe.LEFT, false));
        assertEquals(4, host.lastSwitchedTabId);

        assertTrue(controller.handleBarSwipe(BrowserGestures.Swipe.DOWN, false));
        assertTrue(host.tabGridOpened);

        host.gesturesEnabled = false;
        assertFalse(controller.handleBarSwipe(BrowserGestures.Swipe.RIGHT, false));
    }
}
