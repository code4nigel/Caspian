/**
 * tabs.js — Control Sheet Tabs, Tab Groups, Undo & Favicon module.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  if (root) {
    root.CaspianControl = root.CaspianControl || {};
    root.CaspianControl.createTabsModule = api.createTabsModule;
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  function parseArraySafe(val) {
    if (Array.isArray(val)) return val.slice();
    if (typeof val !== 'string' || !val.trim()) return [];
    try {
      const parsed = JSON.parse(val);
      return Array.isArray(parsed) ? parsed : [];
    } catch (_) {
      return [];
    }
  }

  function createTabsModule(deps) {
    const options = deps || {};
    const bridgeClient = options.bridgeClient || null;
    const doc = options.document !== undefined
      ? options.document
      : (typeof document !== 'undefined' ? document : null);

    const state = {
      openTabs: [],
      tabGroups: [],
      undoCount: 0,
      favicons: {}
    };

    function getOpenTabs() {
      if (!bridgeClient || typeof bridgeClient.getOpenTabs !== 'function') {
        return state.openTabs.slice();
      }
      state.openTabs = parseArraySafe(bridgeClient.getOpenTabs());
      return state.openTabs.slice();
    }

    function switchTab(id) {
      if (!bridgeClient || typeof bridgeClient.switchToTab !== 'function') return false;
      bridgeClient.switchToTab(id);
      return true;
    }

    function closeTab(id) {
      if (!bridgeClient || typeof bridgeClient.closeTab !== 'function') return false;
      bridgeClient.closeTab(id);
      state.openTabs = state.openTabs.filter(function (t) { return t && t.id !== id; });
      return true;
    }

    function createTab(url) {
      if (!bridgeClient || typeof bridgeClient.createNewTab !== 'function') return false;
      bridgeClient.createNewTab(url || '');
      return true;
    }

    function reloadTabGroups() {
      if (!bridgeClient || typeof bridgeClient.getTabGroups !== 'function') {
        return state.tabGroups.slice();
      }
      state.tabGroups = parseArraySafe(bridgeClient.getTabGroups());
      return state.tabGroups.slice();
    }

    function createGroup(name, color) {
      if (!bridgeClient || typeof bridgeClient.createTabGroup !== 'function') return null;
      const created = bridgeClient.createTabGroup(name, color);
      reloadTabGroups();
      return created;
    }

    function deleteGroup(id) {
      if (!bridgeClient || typeof bridgeClient.deleteTabGroup !== 'function') return false;
      bridgeClient.deleteTabGroup(id);
      state.tabGroups = state.tabGroups.filter(function (g) { return g && g.id !== id; });
      return true;
    }

    function assignTab(tabId, groupId) {
      if (!bridgeClient || typeof bridgeClient.assignTabToGroup !== 'function') return false;
      bridgeClient.assignTabToGroup(tabId, groupId);
      reloadTabGroups();
      return true;
    }

    function toggleCollapse(groupId) {
      if (!bridgeClient || typeof bridgeClient.toggleTabGroupCollapse !== 'function') return false;
      bridgeClient.toggleTabGroupCollapse(groupId);
      state.tabGroups = state.tabGroups.map(function (g) {
        if (g && g.id === groupId) {
          return Object.assign({}, g, { collapsed: !g.collapsed });
        }
        return g;
      });
      return true;
    }

    function updateUndoButtonState() {
      const count = bridgeClient && typeof bridgeClient.getUndoStackCount === 'function'
        ? Number(bridgeClient.getUndoStackCount() || 0)
        : 0;
      state.undoCount = Number.isNaN(count) ? 0 : count;
      if (doc && typeof doc.getElementById === 'function') {
        const btn = doc.getElementById('undo-close-tab-btn');
        if (btn) {
          btn.disabled = state.undoCount <= 0;
        }
      }
      return state.undoCount;
    }

    function undoCloseTab() {
      if (!bridgeClient || typeof bridgeClient.undoCloseTab !== 'function') return false;
      bridgeClient.undoCloseTab();
      updateUndoButtonState();
      return true;
    }

    function onTabFaviconReceived(tabId, faviconB64) {
      if (tabId === undefined || tabId === null) return false;
      state.favicons[String(tabId)] = String(faviconB64 || '');
      state.openTabs = state.openTabs.map(function (tab) {
        if (tab && String(tab.id) === String(tabId)) {
          return Object.assign({}, tab, { favicon: faviconB64 });
        }
        return tab;
      });
      return true;
    }

    function getState() {
      return {
        openTabs: state.openTabs.slice(),
        tabGroups: state.tabGroups.slice(),
        undoCount: state.undoCount,
        favicons: Object.assign({}, state.favicons)
      };
    }

    return {
      getOpenTabs: getOpenTabs,
      switchTab: switchTab,
      closeTab: closeTab,
      createTab: createTab,
      reloadTabGroups: reloadTabGroups,
      createGroup: createGroup,
      deleteGroup: deleteGroup,
      assignTab: assignTab,
      toggleCollapse: toggleCollapse,
      undoCloseTab: undoCloseTab,
      updateUndoButtonState: updateUndoButtonState,
      onTabFaviconReceived: onTabFaviconReceived,
      getState: getState
    };
  }

  return {
    createTabsModule: createTabsModule
  };
});
