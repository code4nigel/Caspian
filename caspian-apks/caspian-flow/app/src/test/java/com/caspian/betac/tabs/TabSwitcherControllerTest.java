package com.caspian.betac.tabs;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class TabSwitcherControllerTest {

    private TabController tabController;
    private TabSwitcherController switcher;

    @Before
    public void setUp() {
        tabController = new TabController();
        switcher = new TabSwitcherController(tabController);
    }

    private TabSwitcherController.TabItem makeTab(int id, String title, String url, boolean incognito) {
        return new TabSwitcherController.TabItem(id, title, url, "web", null, incognito);
    }

    @Test
    public void testTabRegistrationAndSelectionSyncsWithTabController() {
        TabSwitcherController.TabItem t1 = makeTab(1, "Hub", "https://hub.local", false);
        TabSwitcherController.TabItem t2 = makeTab(2, "Docs", "https://docs.local", false);
        TabSwitcherController.TabItem t3 = makeTab(3, "Mail", "https://mail.local", false);

        switcher.registerTab(t1, true);
        switcher.registerTab(t2, false);
        switcher.registerTab(t3, true);

        assertEquals(3, switcher.getTabs().size());
        assertEquals(3, tabController.getTabCount());
        assertEquals(3, switcher.getActiveTabId());
        assertEquals(3, tabController.getActiveTabId());
        assertSame(t2, switcher.getTabById(2));

        assertTrue(switcher.selectTab(2));
        assertEquals(2, switcher.getActiveTabId());
        assertEquals(2, tabController.getActiveTabId());
        assertFalse(switcher.selectTab(999));
    }

    @Test
    public void testGroupCreationCollapseAndUngroup() {
        TabSwitcherController.TabItem t1 = makeTab(1, "Alpha", "https://a.local", false);
        TabSwitcherController.TabItem t2 = makeTab(2, "Beta", "https://b.local", false);
        TabSwitcherController.TabItem t3 = makeTab(3, "Gamma", "https://c.local", false);
        switcher.registerTab(t1, true);
        switcher.registerTab(t2, false);
        switcher.registerTab(t3, false);

        TabSwitcherController.TabGroup group = switcher.createGroup(
                "grp_work", "Work", "#00E5FF", "💼", Arrays.asList(1, 2)
        );
        assertEquals(1, switcher.getGroups().size());
        assertEquals("grp_work", switcher.getGroupByTabId(1).id);
        assertEquals("grp_work", switcher.getGroupByTabId(2).id);
        assertNull(switcher.getGroupByTabId(3));
        assertEquals(1, tabController.getTabGroups().size());
        assertTrue(tabController.validateInvariants());

        // Collapse / expand strip state
        assertFalse(switcher.isStripGroupCollapsed("grp_work"));
        assertTrue(switcher.toggleStripGroupCollapsed("grp_work"));
        assertTrue(switcher.isStripGroupCollapsed("grp_work"));
        assertFalse(switcher.toggleStripGroupCollapsed("grp_work"));
        assertFalse(switcher.isStripGroupCollapsed("grp_work"));

        // Move tab 3 into existing group & reorder within group
        assertTrue(switcher.addTabToGroup(3, "grp_work"));
        assertEquals(Arrays.asList(1, 2, 3), group.tabIds);
        assertTrue(switcher.reorderGroupTab("grp_work", 3, 1));
        assertEquals(Arrays.asList(3, 1, 2), group.tabIds);

        // Ungroup cleans currentGridGroupId, collapsed state, and TabController
        switcher.setCurrentGridGroupId("grp_work");
        switcher.toggleStripGroupCollapsed("grp_work");
        assertTrue(switcher.ungroup("grp_work"));
        assertEquals(0, switcher.getGroups().size());
        assertEquals(0, tabController.getTabGroups().size());
        assertNull(switcher.getCurrentGridGroupId());
        assertFalse(switcher.isStripGroupCollapsed("grp_work"));
    }

    @Test
    public void testMultiTabDragReorderingSyncsBothLists() {
        for (int i = 1; i <= 4; i++) {
            switcher.registerTab(makeTab(i, "Tab " + i, "https://t" + i + ".local", false), i == 1);
        }

        switcher.selectTabInGrid(2);
        switcher.selectTabInGrid(4);
        TabSwitcherController.MultiTabDragState drag =
                switcher.beginMultiTabDrag(switcher.getSelectedTabIds(), 2);
        assertSame(drag, switcher.getActiveDragState());
        assertEquals(2, drag.anchorTabId);
        assertTrue(drag.tabIds.containsAll(Arrays.asList(2, 4)));

        // Drag tabs [2, 4] before tab 1 -> expected order [2, 4, 1, 3]
        int moved = switcher.reorderTabsByDrag(drag.tabIds, 1);
        switcher.endMultiTabDrag();
        assertNull(switcher.getActiveDragState());
        assertEquals(2, moved);

        List<TabSwitcherController.TabItem> ordered = switcher.getTabs();
        assertEquals(2, ordered.get(0).id);
        assertEquals(4, ordered.get(1).id);
        assertEquals(1, ordered.get(2).id);
        assertEquals(3, ordered.get(3).id);

        List<TabState> controllerOrder = tabController.getTabs();
        assertEquals(2, controllerOrder.get(0).id);
        assertEquals(4, controllerOrder.get(1).id);
        assertEquals(1, controllerOrder.get(2).id);
        assertEquals(3, controllerOrder.get(3).id);
        assertTrue(tabController.validateInvariants());
    }

    @Test
    public void testClosedTabUndoStackGroupMetadataCapAndIncognitoExclusion() {
        TabSwitcherController.TabItem t1 = makeTab(10, "Research", "https://r.local", false);
        TabSwitcherController.TabItem tIncog = makeTab(11, "Secret", "https://s.local", true);
        switcher.registerTab(t1, true);
        switcher.registerTab(tIncog, false);
        switcher.createGroup("grp_res", "Research", "#FF00AA", "🔬", Collections.singletonList(10));

        // Incognito is excluded from pushClosedTab
        assertFalse(switcher.pushClosedTab(tIncog));
        assertFalse(switcher.hasClosedTabsToUndo());

        // Grouped tab captures group metadata
        assertTrue(switcher.pushClosedTab(t1));
        assertTrue(switcher.hasClosedTabsToUndo());
        List<TabSwitcherController.ClosedTabRecord> popped = switcher.popLastClosedBatch();
        assertNotNull(popped);
        assertEquals(1, popped.size());
        assertEquals("grp_res", popped.get(0).groupId);
        assertEquals("Research", popped.get(0).groupTitle);
        assertFalse(switcher.hasClosedTabsToUndo());

        // Restoring into dissolved group recreates it cleanly
        switcher.ungroup("grp_res");
        assertTrue(switcher.restoreGroupMembershipForTab(12, popped.get(0)));
        TabSwitcherController.TabGroup restoredGroup = switcher.getGroupById("grp_res");
        assertNotNull(restoredGroup);
        assertTrue(restoredGroup.tabIds.contains(12));

        // Enforce 30-batch FIFO cap
        for (int i = 1; i <= 35; i++) {
            TabSwitcherController.TabItem tab = makeTab(100 + i, "Tab " + i, "https://x" + i + ".local", false);
            switcher.pushClosedTab(tab);
        }
        assertEquals(TabSwitcherController.MAX_CLOSED_BATCHES, switcher.getClosedTabBatches().size());
        List<TabSwitcherController.ClosedTabRecord> newest = switcher.popLastClosedBatch();
        assertEquals("Tab 35", newest.get(0).title);

        switcher.clearClosedTabs();
        assertFalse(switcher.hasClosedTabsToUndo());
    }
}
