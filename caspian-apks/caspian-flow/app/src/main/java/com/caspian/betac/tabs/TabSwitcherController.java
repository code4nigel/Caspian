package com.caspian.betac.tabs;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.caspian.betac.R;
import com.caspian.betac.browser.BrowserChrome;
import com.caspian.betac.browser.FloatingBrowserWindow;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orchestrates tab switcher state: live tab runtimes, tab groups, grid selection,
 * multi-tab drag reordering, closed-tab undo batches, and tab switcher chrome styling.
 *
 * <p>Pure domain operations are JVM-testable without Robolectric; Android view styling
 * methods live cleanly in dedicated static UI helpers.
 */
public class TabSwitcherController {

    public static final int MAX_CLOSED_BATCHES = 30;

    public static class TabItem {
        public int id;
        public String title;
        public String nickname;
        public String url;
        public String service;
        public WebView webView;
        public boolean isLoading = false;
        public boolean isDesktop = false;
        public boolean isReaderMode = false;
        public boolean isMuted = false;
        public boolean isPlayingAudio = false;
        public boolean isFavorite = false;
        public boolean isIncognito = false;
        public String pendingPrompt = null;
        public Bitmap snapshotBitmap = null;
        public long lastActivatedAt;
        public String faviconB64 = null;
        public String favicon64 = null;
        public String touchIconUrl = null;
        public String caskId = TabState.DEFAULT_CASK_ID;
        public String caskName = "Caspian Cask";
        public String caskIcon = "🌊";
        public String caskColor = "#1B4264";
        public int splitPartnerId = -1;
        public int splitOrientation = 1;
        public String splitRole = "";
        public String splitName = "";
        public boolean isRestoredFromSavedState = false;
        public boolean userExplicitFullOmnibox = false;
        public TabState state;

        public TabItem(int id, String title, String url, String service, WebView webView, boolean isIncognito) {
            this(id, title, url, service, webView, isIncognito, null);
        }

        public TabItem(int id, String title, String url, String service, WebView webView, boolean isIncognito, TabState state) {
            this.id = id;
            this.title = title;
            this.url = url;
            this.service = service;
            this.webView = webView;
            this.isIncognito = isIncognito;
            this.state = state != null ? state : new TabState(id, title, url, service, isIncognito);
            syncFromState();
        }

        public void syncToState() {
            if (state == null) state = new TabState(id, title, url, service, isIncognito);
            state.id = id;
            state.title = title;
            state.nickname = nickname;
            state.url = url;
            state.service = service;
            state.isDesktop = isDesktop;
            state.isIncognito = isIncognito;
            state.isMuted = isMuted;
            state.isFavorite = isFavorite;
            state.splitPartnerId = splitPartnerId;
            state.splitRole = splitRole != null ? splitRole : "";
            state.splitOrientation = splitOrientation;
            state.splitName = splitName != null ? splitName : "";
            state.caskId = caskId != null ? caskId : TabState.DEFAULT_CASK_ID;
            state.caskName = caskName != null ? caskName : "Caspian Cask";
            state.caskIcon = caskIcon != null ? caskIcon : "🌊";
            state.caskColor = caskColor != null ? caskColor : "#1B4264";
            state.lastActivatedAt = lastActivatedAt;
        }

        public void syncFromState() {
            if (state == null) return;
            this.id = state.id;
            if (state.title != null) this.title = state.title;
            if (state.nickname != null) this.nickname = state.nickname;
            if (state.url != null) this.url = state.url;
            if (state.service != null) this.service = state.service;
            this.isDesktop = state.isDesktop;
            this.isIncognito = state.isIncognito;
            this.isMuted = state.isMuted;
            this.isFavorite = state.isFavorite;
            this.splitPartnerId = state.splitPartnerId;
            this.splitRole = state.splitRole;
            this.splitOrientation = state.splitOrientation;
            this.splitName = state.splitName;
            this.caskId = state.caskId;
            this.caskName = state.caskName;
            this.caskIcon = state.caskIcon;
            this.caskColor = state.caskColor;
            this.lastActivatedAt = state.lastActivatedAt;
        }
    }

    public static class TabGroup {
        public String id;
        public String title;
        public String color;
        public String icon;
        public boolean isFavorite = false;
        public final List<Integer> tabIds = new ArrayList<>();

        public TabGroup(String id, String title, String color, String icon) {
            this.id = id;
            this.title = title;
            this.color = color != null ? color : "#ef4444";
            this.icon = icon != null ? icon : "📁";
        }
    }

    public static class MultiTabDragState {
        public final List<Integer> tabIds = new ArrayList<>();
        public final int anchorTabId;

        public MultiTabDragState(Collection<Integer> ids, int anchor) {
            if (ids != null) {
                this.tabIds.addAll(ids);
            }
            this.anchorTabId = anchor;
        }
    }

    public static class ClosedTabRecord {
        public String service;
        public String pendingPrompt;
        public String url;
        public boolean isIncognito;
        public String title;
        public String caskId;
        public boolean isFavorite;
        public String faviconB64;
        public String favicon64;
        public String touchIconUrl;
        public String groupId;
        public String groupTitle;
        public String groupColor;
        public String groupIcon;

        public ClosedTabRecord(TabItem tab) {
            this(tab, null, null, null, null);
        }

        public ClosedTabRecord(TabItem tab, String groupId, String groupTitle, String groupColor, String groupIcon) {
            this.service = tab.service;
            this.pendingPrompt = tab.pendingPrompt;
            this.url = tab.url;
            this.isIncognito = tab.isIncognito;
            this.title = tab.title;
            this.caskId = tab.caskId;
            this.isFavorite = tab.isFavorite;
            this.faviconB64 = tab.faviconB64;
            this.favicon64 = tab.favicon64;
            this.touchIconUrl = tab.touchIconUrl;
            this.groupId = groupId;
            this.groupTitle = groupTitle;
            this.groupColor = groupColor;
            this.groupIcon = groupIcon;
        }
    }

    private final TabController tabController;
    private final List<TabItem> tabsList = new ArrayList<>();
    private final Map<Integer, TabItem> tabRuntimes = new ConcurrentHashMap<>();
    private final List<TabGroup> tabGroupsList = new ArrayList<>();
    private final Set<String> collapsedStripGroupIds = new HashSet<>();
    private final Set<Integer> selectedGridTabIds = new HashSet<>();
    private final List<List<ClosedTabRecord>> closedTabBatches = new ArrayList<>();

    private String currentGridGroupId = null;
    private boolean gridSelectionMode = false;
    private MultiTabDragState activeDragState = null;

    public TabSwitcherController() {
        this(new TabController());
    }

    public TabSwitcherController(TabController tabController) {
        this.tabController = tabController != null ? tabController : new TabController();
    }

    public TabController getTabController() {
        return tabController;
    }

    // --- Collection Views & Backing Stores ---

    public List<TabItem> getTabs() {
        return Collections.unmodifiableList(tabsList);
    }

    public List<TabItem> getTabsMutable() {
        return tabsList;
    }

    public Map<Integer, TabItem> getTabRuntimes() {
        return tabRuntimes;
    }

    public List<TabGroup> getGroups() {
        return Collections.unmodifiableList(tabGroupsList);
    }

    public List<TabGroup> getGroupsMutable() {
        return tabGroupsList;
    }

    public Set<String> getCollapsedStripGroupIds() {
        return collapsedStripGroupIds;
    }

    public Set<Integer> getSelectedTabIds() {
        return selectedGridTabIds;
    }

    public List<List<ClosedTabRecord>> getClosedTabBatchesMutable() {
        return closedTabBatches;
    }

    public List<List<ClosedTabRecord>> getClosedTabBatches() {
        return Collections.unmodifiableList(closedTabBatches);
    }

    // --- Tab Registration, Lookup & Selection ---

    public TabItem getTabById(int tabId) {
        TabItem runtime = tabRuntimes.get(tabId);
        if (runtime != null) return runtime;
        for (TabItem item : tabsList) {
            if (item != null && item.id == tabId) {
                tabRuntimes.put(tabId, item);
                return item;
            }
        }
        return null;
    }

    public int getActiveTabId() {
        return tabController.getActiveTabId();
    }

    public TabItem registerTab(TabItem item, boolean switchTo) {
        if (item == null) return null;
        item.syncToState();
        tabRuntimes.put(item.id, item);

        boolean replaced = false;
        for (int i = 0; i < tabsList.size(); i++) {
            TabItem existing = tabsList.get(i);
            if (existing != null && existing.id == item.id) {
                tabsList.set(i, item);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            tabsList.add(item);
        }

        if (tabController.getTabById(item.id) == null) {
            tabController.addTab(item.state, switchTo);
        } else if (switchTo) {
            tabController.switchToTab(item.id);
        }
        return item;
    }

    public boolean selectTab(int tabId) {
        if (getTabById(tabId) == null) return false;
        return tabController.switchToTab(tabId);
    }

    public void syncOrderToController(int activeTabId, int secondarySplitTabId, int splitModeState, float splitRatio) {
        List<TabState> states = new ArrayList<>();
        for (TabItem item : tabsList) {
            if (item == null) continue;
            item.syncToState();
            states.add(item.state);
        }
        tabController.syncFromTabStates(states, activeTabId, secondarySplitTabId, splitModeState, splitRatio);
    }

    // --- Tab Groups ---

    public TabGroup getGroupById(String groupId) {
        if (groupId == null) return null;
        for (TabGroup g : tabGroupsList) {
            if (groupId.equals(g.id)) {
                return g;
            }
        }
        return null;
    }

    public TabGroup getGroupByTabId(int tabId) {
        for (TabGroup g : tabGroupsList) {
            if (g.tabIds != null && g.tabIds.contains(tabId)) {
                return g;
            }
        }
        return null;
    }

    public TabGroup createGroup(String groupId, String title, String color, String icon, Collection<Integer> memberTabIds) {
        String resolvedId = (groupId != null && !groupId.isEmpty())
                ? groupId
                : ("group_" + System.currentTimeMillis());
        String resolvedTitle = (title != null && !title.trim().isEmpty())
                ? title.trim()
                : ("Group " + (tabGroupsList.size() + 1));

        TabGroup newGroup = new TabGroup(resolvedId, resolvedTitle, color, icon);
        if (memberTabIds != null) {
            for (Integer tid : memberTabIds) {
                if (tid == null) continue;
                for (TabGroup existing : tabGroupsList) {
                    existing.tabIds.remove(tid);
                }
                if (!newGroup.tabIds.contains(tid)) {
                    newGroup.tabIds.add(tid);
                }
            }
        }
        pruneEmptyGroups();
        tabGroupsList.add(newGroup);
        syncGroupsToControllerIfPopulated();
        return newGroup;
    }

    public boolean ungroup(String groupId) {
        if (groupId == null) return false;
        boolean removed = tabGroupsList.removeIf(g -> groupId.equals(g.id));
        if (groupId.equals(currentGridGroupId)) {
            currentGridGroupId = null;
        }
        collapsedStripGroupIds.remove(groupId);
        if (removed) {
            tabController.removeTabGroup(groupId);
        }
        return removed;
    }

    public void removeTabFromAllGroups(int tabId) {
        for (TabGroup g : tabGroupsList) {
            g.tabIds.remove((Integer) tabId);
        }
        pruneEmptyGroups();
        ensureValidCurrentGridGroup();
        syncGroupsToControllerIfPopulated();
    }

    public void removeTabsFromAllGroups(Collection<Integer> tabIds) {
        if (tabIds == null || tabIds.isEmpty()) return;
        for (TabGroup g : tabGroupsList) {
            g.tabIds.removeAll(tabIds);
        }
        pruneEmptyGroups();
        ensureValidCurrentGridGroup();
        syncGroupsToControllerIfPopulated();
    }

    public boolean addTabToGroup(int tabId, String groupId) {
        TabGroup targetGroup = getGroupById(groupId);
        if (targetGroup == null || getTabById(tabId) == null) return false;
        for (TabGroup g : tabGroupsList) {
            g.tabIds.remove((Integer) tabId);
        }
        if (!targetGroup.tabIds.contains(tabId)) {
            targetGroup.tabIds.add(tabId);
        }
        pruneEmptyGroups();
        ensureValidCurrentGridGroup();
        syncGroupsToControllerIfPopulated();
        return true;
    }

    public TabGroup mergeTabsIntoGroup(int sourceTabId, int targetTabId, String newGroupId, String color, String icon) {
        TabItem sourceTab = getTabById(sourceTabId);
        TabItem targetTab = getTabById(targetTabId);
        if (sourceTab == null || targetTab == null || sourceTabId == targetTabId) return null;

        TabGroup existingGroup = getGroupByTabId(targetTabId);
        if (existingGroup != null) {
            for (TabGroup g : tabGroupsList) {
                g.tabIds.remove((Integer) sourceTabId);
            }
            if (!existingGroup.tabIds.contains(sourceTabId)) {
                existingGroup.tabIds.add(sourceTabId);
            }
            pruneEmptyGroups();
            ensureValidCurrentGridGroup();
            syncGroupsToControllerIfPopulated();
            return existingGroup;
        }

        for (TabGroup g : tabGroupsList) {
            g.tabIds.remove((Integer) sourceTabId);
            g.tabIds.remove((Integer) targetTabId);
        }
        String groupTitle = "Group (" + (targetTab.title != null ? targetTab.title : "Tabs") + ")";
        if (groupTitle.length() > 22) {
            groupTitle = groupTitle.substring(0, 20) + "…";
        }
        TabGroup newGroup = new TabGroup(
                (newGroupId != null && !newGroupId.isEmpty()) ? newGroupId : ("group_" + System.currentTimeMillis()),
                groupTitle,
                color != null ? color : "#00E5FF",
                icon != null ? icon : "📁"
        );
        newGroup.tabIds.add(targetTabId);
        newGroup.tabIds.add(sourceTabId);
        pruneEmptyGroups();
        tabGroupsList.add(newGroup);
        ensureValidCurrentGridGroup();
        syncGroupsToControllerIfPopulated();
        return newGroup;
    }

    public boolean moveGroup(TabGroup srcGroup, int toIdx) {
        if (srcGroup == null) return false;
        int fromIdx = tabGroupsList.indexOf(srcGroup);
        if (fromIdx == -1 || toIdx < 0 || toIdx >= tabGroupsList.size() || fromIdx == toIdx) {
            return false;
        }
        tabGroupsList.remove(fromIdx);
        tabGroupsList.add(toIdx, srcGroup);
        return true;
    }

    public boolean reorderGroupTab(String groupId, int sourceTabId, int targetTabId) {
        TabGroup activeGroup = getGroupById(groupId);
        if (activeGroup == null || sourceTabId == targetTabId) return false;
        int fromIdx = activeGroup.tabIds.indexOf(sourceTabId);
        int toIdx = activeGroup.tabIds.indexOf(targetTabId);
        if (fromIdx == -1 || toIdx == -1 || fromIdx == toIdx) return false;
        activeGroup.tabIds.remove(fromIdx);
        activeGroup.tabIds.add(toIdx, sourceTabId);
        return true;
    }

    public void pruneEmptyGroups() {
        tabGroupsList.removeIf(g -> g.tabIds.isEmpty());
    }

    public boolean toggleStripGroupCollapsed(String groupId) {
        if (groupId == null) return false;
        if (collapsedStripGroupIds.contains(groupId)) {
            collapsedStripGroupIds.remove(groupId);
            return false;
        }
        collapsedStripGroupIds.add(groupId);
        return true;
    }

    public boolean isStripGroupCollapsed(String groupId) {
        return groupId != null && collapsedStripGroupIds.contains(groupId);
    }

    public String getCurrentGridGroupId() {
        return currentGridGroupId;
    }

    public void setCurrentGridGroupId(String groupId) {
        this.currentGridGroupId = groupId;
    }

    public void ensureValidCurrentGridGroup() {
        if (currentGridGroupId != null && getGroupById(currentGridGroupId) == null) {
            currentGridGroupId = null;
        }
    }

    private void syncGroupsToControllerIfPopulated() {
        if (tabController.getTabs().isEmpty()) return;
        for (TabController.TabGroupState existing : new ArrayList<>(tabController.getTabGroups())) {
            tabController.removeTabGroup(existing.id);
        }
        for (TabGroup g : tabGroupsList) {
            TabController.TabGroupState state = new TabController.TabGroupState(g.id, g.title, g.color, g.icon);
            state.isFavorite = g.isFavorite;
            for (Integer tid : g.tabIds) {
                if (tabController.getTabById(tid) != null) {
                    state.tabIds.add(tid);
                }
            }
            if (!state.tabIds.isEmpty()) {
                tabController.addTabGroup(state);
            }
        }
    }

    // --- Grid Selection Mode ---

    public boolean isGridSelectionMode() {
        return gridSelectionMode;
    }

    public void setGridSelectionMode(boolean enabled) {
        this.gridSelectionMode = enabled;
        if (!enabled) {
            selectedGridTabIds.clear();
        }
    }

    public boolean isTabSelected(int tabId) {
        return selectedGridTabIds.contains(tabId);
    }

    public void selectTabInGrid(int tabId) {
        selectedGridTabIds.add(tabId);
    }

    public boolean toggleTabSelection(int tabId) {
        if (selectedGridTabIds.contains(tabId)) {
            selectedGridTabIds.remove(tabId);
            if (selectedGridTabIds.isEmpty()) {
                gridSelectionMode = false;
            }
            return false;
        }
        selectedGridTabIds.add(tabId);
        return true;
    }

    public void clearSelection() {
        selectedGridTabIds.clear();
        gridSelectionMode = false;
    }

    // --- Multi-Tab Drag & Reordering ---

    public MultiTabDragState beginMultiTabDrag(Collection<Integer> tabIds, int anchorTabId) {
        activeDragState = new MultiTabDragState(tabIds, anchorTabId);
        return activeDragState;
    }

    public MultiTabDragState getActiveDragState() {
        return activeDragState;
    }

    public void endMultiTabDrag() {
        activeDragState = null;
    }

    /**
     * Reorders {@code draggedTabIds} preserving their relative list order and placing them
     * at the position of {@code targetTabId} (or at the end when {@code targetTabId == null}
     * or no longer present after removing dragged items).
     */
    public int reorderTabsByDrag(Collection<Integer> draggedTabIds, Integer targetTabId) {
        if (draggedTabIds == null || draggedTabIds.isEmpty()) return 0;

        Set<Integer> moveSet = new HashSet<>(draggedTabIds);
        List<TabItem> tabsToMove = new ArrayList<>();
        for (TabItem t : tabsList) {
            if (t != null && moveSet.contains(t.id)) {
                tabsToMove.add(t);
            }
        }
        if (tabsToMove.isEmpty()) return 0;

        TabItem targetTab = targetTabId != null ? getTabById(targetTabId) : null;
        tabsList.removeAll(tabsToMove);

        int insertIdx = targetTab != null ? tabsList.indexOf(targetTab) : tabsList.size();
        if (insertIdx < 0) insertIdx = tabsList.size();
        tabsList.addAll(insertIdx, tabsToMove);

        syncOrderToController(
                tabController.getActiveTabId(),
                tabController.getSecondarySplitTabId(),
                tabController.getSplitModeState(),
                tabController.getSplitRatio()
        );
        return tabsToMove.size();
    }

    public boolean reorderSingleTab(int sourceTabId, int targetIndex) {
        TabItem sourceTab = getTabById(sourceTabId);
        if (sourceTab == null) return false;
        int fromIdx = tabsList.indexOf(sourceTab);
        if (fromIdx == -1 || targetIndex < 0 || targetIndex >= tabsList.size() || fromIdx == targetIndex) {
            return false;
        }
        tabsList.remove(fromIdx);
        tabsList.add(targetIndex, sourceTab);
        syncOrderToController(
                tabController.getActiveTabId(),
                tabController.getSecondarySplitTabId(),
                tabController.getSplitModeState(),
                tabController.getSplitRatio()
        );
        return true;
    }

    public boolean reorderTabByIds(List<Integer> orderedIds) {
        if (orderedIds == null || orderedIds.size() != tabsList.size()) return false;
        List<TabItem> reordered = new ArrayList<>(tabsList.size());
        for (Integer id : orderedIds) {
            if (id == null) return false;
            TabItem found = null;
            for (TabItem item : tabsList) {
                if (item != null && item.id == id) {
                    found = item;
                    break;
                }
            }
            if (found == null || reordered.contains(found)) {
                return false;
            }
            reordered.add(found);
        }
        tabsList.clear();
        tabsList.addAll(reordered);
        syncOrderToController(
                tabController.getActiveTabId(),
                tabController.getSecondarySplitTabId(),
                tabController.getSplitModeState(),
                tabController.getSplitRatio()
        );
        return true;
    }

    // --- Closed-Tab Undo Stack ---

    public ClosedTabRecord createClosedTabRecord(TabItem tab) {
        if (tab == null) return null;
        TabGroup g = getGroupByTabId(tab.id);
        if (g != null) {
            return new ClosedTabRecord(tab, g.id, g.title, g.color, g.icon);
        }
        return new ClosedTabRecord(tab);
    }

    public boolean pushClosedTab(TabItem tab) {
        if (tab == null || tab.isIncognito) return false;
        List<ClosedTabRecord> batch = new ArrayList<>(1);
        batch.add(createClosedTabRecord(tab));
        return pushClosedBatch(batch);
    }

    public boolean pushClosedBatch(List<ClosedTabRecord> batch) {
        if (batch == null || batch.isEmpty()) return false;
        closedTabBatches.add(new ArrayList<>(batch));
        while (closedTabBatches.size() > MAX_CLOSED_BATCHES) {
            closedTabBatches.remove(0);
        }
        return true;
    }

    public boolean hasClosedTabsToUndo() {
        return !closedTabBatches.isEmpty();
    }

    public List<ClosedTabRecord> peekLastClosedBatch() {
        if (closedTabBatches.isEmpty()) return null;
        return Collections.unmodifiableList(closedTabBatches.get(closedTabBatches.size() - 1));
    }

    public List<ClosedTabRecord> popLastClosedBatch() {
        if (closedTabBatches.isEmpty()) return null;
        return closedTabBatches.remove(closedTabBatches.size() - 1);
    }

    public void clearClosedTabs() {
        closedTabBatches.clear();
    }

    public boolean restoreGroupMembershipForTab(int restoredTabId, ClosedTabRecord rec) {
        if (rec == null || rec.groupId == null) return false;
        TabGroup targetGroup = getGroupById(rec.groupId);
        if (targetGroup == null && rec.groupTitle != null) {
            targetGroup = new TabGroup(rec.groupId, rec.groupTitle, rec.groupColor, rec.groupIcon);
            tabGroupsList.add(targetGroup);
        }
        if (targetGroup != null && !targetGroup.tabIds.contains(restoredTabId)) {
            targetGroup.tabIds.add(restoredTabId);
            syncGroupsToControllerIfPopulated();
            return true;
        }
        return false;
    }

    // --- Tab Switcher Chrome Styling Helpers (Absorbed from TabSwitcherChrome) ---

    public static void applyControls(View root, BrowserChrome chrome, boolean dark) {
        Context context = root.getContext();
        root.setBackgroundColor(chrome.background);
        root.findViewById(R.id.tab_grid_bottom_dock).setBackground(chrome.elevatedPanel(context, 26));
        for (int id : new int[]{R.id.tab_grid_search_box, R.id.tab_grid_top_actions}) {
            root.findViewById(id).setBackground(chrome.borderlessFill(context, 22));
        }
        root.findViewById(R.id.tab_grid_group_banner).setBackground(chrome.panel(context, 18));
        for (int id : new int[]{R.id.btn_tab_dock_new_tab, R.id.btn_tab_dock_close, R.id.btn_tab_grid_undo}) {
            root.findViewById(id).setBackground(chrome.elevatedPanel(context, 24));
        }
        for (int id : new int[]{R.id.btn_tab_grid_favorite, R.id.btn_tab_grid_filter,
                R.id.btn_tab_grid_top_deselect, R.id.btn_tab_grid_group_edit, R.id.btn_tab_grid_group_ungroup}) {
            root.findViewById(id).setBackground(FloatingBrowserWindow.button(context, chrome, false, 24));
        }
        for (int id : new int[]{R.id.btn_tab_grid_top_split, R.id.tab_grid_fab_add}) {
            root.findViewById(id).setBackground(FloatingBrowserWindow.button(context, chrome, true, 24));
        }
        for (int id : new int[]{R.id.tab_grid_filter_icon, R.id.tab_grid_search_icon, R.id.tab_dock_close_icon}) {
            ((ImageView) root.findViewById(id)).setColorFilter(chrome.muted);
        }
        ((ImageView) root.findViewById(R.id.tab_dock_new_tab_icon)).setColorFilter(chrome.accent);
        for (int id : new int[]{R.id.btn_tab_dock_make_group, R.id.btn_tab_dock_select, R.id.tab_grid_group_banner_title,
                R.id.btn_tab_grid_group_edit, R.id.btn_tab_grid_group_ungroup, R.id.btn_tab_grid_top_deselect}) {
            ((TextView) root.findViewById(id)).setTextColor(chrome.text);
        }
        ((TextView) root.findViewById(R.id.btn_tab_grid_group_close)).setTextColor(chrome.muted);
        ((TextView) root.findViewById(R.id.btn_tab_grid_undo)).setTextColor(chrome.accent);
        ((TextView) root.findViewById(R.id.tab_grid_dock_tab_count)).setTextColor(chrome.onTint);
        ((TextView) root.findViewById(R.id.btn_tab_grid_top_split)).setTextColor(chrome.onTint);
        for (int id : new int[]{R.id.btn_tab_grid_top_delete, R.id.btn_tab_grid_group_delete}) {
            TextView button = root.findViewById(id);
            button.setBackground(FloatingBrowserWindow.button(context, chrome, false, 18));
            button.setTextColor(dark ? 0xffffb4bc : 0xffa52237);
        }
        EditText search = root.findViewById(R.id.tab_grid_search_input);
        search.setTextColor(chrome.text);
        search.setHintTextColor(chrome.muted);
    }

    public static GradientDrawable card(Context context, BrowserChrome chrome, boolean active, boolean selected, int radius) {
        GradientDrawable frame = FloatingBrowserWindow.shape(context, chrome.surface, 0, radius);
        styleFrame(context, chrome, frame, active, selected);
        return frame;
    }

    public static void styleFrame(Context context, BrowserChrome chrome, GradientDrawable frame,
                                  boolean active, boolean selected) {
        if (selected || active) {
            frame.setStroke(BrowserChrome.dp(context, 2), selected ? chrome.tint : chrome.accent);
        } else {
            frame.setStroke(0, 0);
        }
    }

    public static int selectionWash(BrowserChrome chrome) {
        return ColorUtils.setAlphaComponent(chrome.tint, 34);
    }

    public static int groupColor(BrowserChrome chrome, String savedColor) {
        try {
            return Color.parseColor(savedColor);
        } catch (IllegalArgumentException | NullPointerException invalidColor) {
            return chrome.accent;
        }
    }
}
