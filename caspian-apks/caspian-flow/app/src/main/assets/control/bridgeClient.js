/**
 * bridgeClient.js — Null-safe, exception-safe wrapper around window.CaspianBridge.
 * Dual WebView-global (window.CaspianControl.bridgeClient / createBridgeClient) + CommonJS.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  if (root) {
    root.CaspianControl = root.CaspianControl || {};
    root.CaspianControl.createBridgeClient = api.createBridgeClient;
    root.CaspianControl.bridgeClient = api.createBridgeClient(
      typeof window !== 'undefined' ? window.CaspianBridge : null
    );
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  function parseJsonPref(raw, fallback) {
    if (Array.isArray(raw) || (raw && typeof raw === 'object')) return raw;
    if (typeof raw !== 'string' || !raw.trim()) return fallback;
    try {
      return JSON.parse(raw);
    } catch (_) {
      return fallback;
    }
  }

  function createBridgeClient(nativeBridge) {
    function getBridge() {
      if (nativeBridge !== undefined) return nativeBridge;
      if (typeof window !== 'undefined' && window.CaspianBridge) {
        return window.CaspianBridge;
      }
      return null;
    }

    function isAvailable() {
      return !!getBridge();
    }

    function has(method) {
      const bridge = getBridge();
      return !!(bridge && typeof bridge[method] === 'function');
    }

    function call(method) {
      const bridge = getBridge();
      if (!bridge || typeof bridge[method] !== 'function') return undefined;
      try {
        const args = Array.prototype.slice.call(arguments, 1);
        return bridge[method].apply(bridge, args);
      } catch (_) {
        return undefined;
      }
    }

    function callFirst(methods, args) {
      const bridge = getBridge();
      if (!bridge) return undefined;
      for (let i = 0; i < methods.length; i++) {
        const name = methods[i];
        if (typeof bridge[name] === 'function') {
          try {
            return bridge[name].apply(bridge, args || []);
          } catch (_) {
            return undefined;
          }
        }
      }
      return undefined;
    }

    function getAppVersion() {
      const v = callFirst(['getAppVersion', 'getAppVersionName'], []);
      return typeof v === 'string' ? v.trim() : (v != null ? String(v).trim() : '');
    }

    function saveSetting(key, val) {
      if (has('saveSetting')) {
        return call('saveSetting', String(key), String(val));
      }
      if (has('savePref')) {
        return call('savePref', String(key), String(val));
      }
      return undefined;
    }

    function getSetting(key, fallback) {
      if (has('getPref')) {
        const res = call('getPref', String(key), fallback === undefined ? null : String(fallback));
        return res !== undefined ? res : fallback;
      }
      if (has('getSetting')) {
        const res = call('getSetting', String(key), fallback);
        return res !== undefined ? res : fallback;
      }
      return fallback;
    }

    function setMasterSfxMuted(muted) {
      return callFirst(['setMasterSfxMuted', 'toggleMasterMute'], [!!muted]);
    }

    function playAssetSound(assetPath) {
      return call('playAssetSound', String(assetPath || ''));
    }

    function getOpenTabs() {
      const raw = callFirst(['getOpenTabs', 'getOpenTabsJson'], []);
      if (Array.isArray(raw)) return raw;
      return parseJsonPref(raw, []);
    }

    function switchToTab(id) {
      return callFirst(['switchTab', 'switchToTab'], [id]);
    }

    function closeTab(id) {
      return call('closeTab', id);
    }

    function createNewTab(url) {
      if (has('openNewTab')) return call('openNewTab', url || '');
      if (has('createNewTab')) return call('createNewTab', url || 'chatgpt');
      return undefined;
    }

    function getTabGroups() {
      if (has('getTabGroups')) {
        return parseJsonPref(call('getTabGroups'), []);
      }
      const pref = getSetting('caspian_tab_groups', '[]');
      return parseJsonPref(pref, []);
    }

    function saveTabGroupsList(groups) {
      const serialized = JSON.stringify(Array.isArray(groups) ? groups : []);
      if (has('savePref')) {
        call('savePref', 'caspian_tab_groups', serialized);
      } else {
        saveSetting('caspian_tab_groups', serialized);
      }
    }

    function createTabGroup(name, color) {
      if (has('createTabGroup')) {
        return call('createTabGroup', name, color);
      }
      const groups = getTabGroups().slice();
      const group = {
        id: 'grp_' + Date.now() + '_' + (groups.length + 1),
        name: String(name || 'Group'),
        color: String(color || '#0A84FF'),
        collapsed: false,
        tabIds: []
      };
      groups.push(group);
      saveTabGroupsList(groups);
      return group;
    }

    function deleteTabGroup(id) {
      if (has('deleteTabGroup')) {
        return call('deleteTabGroup', id);
      }
      const groups = getTabGroups().filter(function (g) { return g && g.id !== id; });
      saveTabGroupsList(groups);
      return groups;
    }

    function assignTabToGroup(tabId, groupId) {
      if (has('assignTabToGroup')) {
        return call('assignTabToGroup', tabId, groupId);
      }
      const groups = getTabGroups().map(function (g) {
        if (!g) return g;
        const ids = Array.isArray(g.tabIds) ? g.tabIds.filter(function (tid) { return tid !== tabId; }) : [];
        if (g.id === groupId) {
          ids.push(tabId);
        }
        return Object.assign({}, g, { tabIds: ids });
      });
      saveTabGroupsList(groups);
      return groups;
    }

    function toggleTabGroupCollapse(groupId) {
      if (has('toggleTabGroupCollapse')) {
        return call('toggleTabGroupCollapse', groupId);
      }
      const groups = getTabGroups().map(function (g) {
        if (g && g.id === groupId) {
          return Object.assign({}, g, { collapsed: !g.collapsed });
        }
        return g;
      });
      saveTabGroupsList(groups);
      return groups;
    }

    function undoCloseTab() {
      return callFirst(['restoreLastClosedTab', 'undoCloseTab'], []);
    }

    function getUndoStackCount() {
      if (has('getUndoStackCount')) {
        const count = call('getUndoStackCount');
        return typeof count === 'number' ? count : 0;
      }
      if (has('hasClosedTabsToUndo')) {
        return call('hasClosedTabsToUndo') ? 1 : 0;
      }
      return 0;
    }

    function getWaveguardStats() {
      const raw = call('getWaveguardStats');
      return parseJsonPref(raw, {});
    }

    function getWaveguardEnabled() {
      if (has('getWaveguardEnabled')) {
        return !!call('getWaveguardEnabled');
      }
      const stats = getWaveguardStats();
      if (typeof stats.globalEnabled === 'boolean') return stats.globalEnabled;
      const pref = getSetting('adblock_enabled', 'true');
      return pref !== 'false' && pref !== false;
    }

    function setWaveguardEnabled(enabled) {
      const next = !!enabled;
      saveSetting('adblock_enabled', next ? 'true' : 'false');
      if (has('setWaveguardEnabled')) {
        return call('setWaveguardEnabled', next);
      }
      if (has('setWaveguardSetting')) {
        return call('setWaveguardSetting', 'global', next);
      }
      return call('toggleAdBlock', next);
    }

    function getWaveguardWhitelist() {
      if (has('getWaveguardWhitelist')) {
        return parseJsonPref(call('getWaveguardWhitelist'), []);
      }
      return parseJsonPref(getSetting('waveguard_whitelist', '[]'), []);
    }

    function addWaveguardWhitelist(domain) {
      const clean = String(domain || '').trim().toLowerCase();
      if (!clean) return getWaveguardWhitelist();
      if (has('addWaveguardWhitelist')) {
        call('addWaveguardWhitelist', clean);
        return getWaveguardWhitelist();
      }
      const list = getWaveguardWhitelist().slice();
      if (list.indexOf(clean) === -1) list.push(clean);
      saveSetting('waveguard_whitelist', JSON.stringify(list));
      return list;
    }

    function removeWaveguardWhitelist(domain) {
      const clean = String(domain || '').trim().toLowerCase();
      if (has('removeWaveguardWhitelist')) {
        call('removeWaveguardWhitelist', clean);
        return getWaveguardWhitelist();
      }
      const list = getWaveguardWhitelist().filter(function (d) { return String(d).toLowerCase() !== clean; });
      saveSetting('waveguard_whitelist', JSON.stringify(list));
      return list;
    }

    function getCasks() {
      const raw = callFirst(['getCaspianCasksJson', 'getCaspianCasks', 'getCasks'], []);
      return parseJsonPref(raw, []);
    }

    function createCask(name, icon, colorHex) {
      if (has('createCaspianCask')) {
        return call('createCaspianCask', name, icon || '🌊', colorHex || 'var(--accent, #0A84FF)');
      }
      return call('createCask', name, icon || '🌊');
    }

    function deleteCask(id) {
      return callFirst(['deleteCaspianCask', 'deleteCask'], [id]);
    }

    function switchCask(id) {
      return callFirst(['switchCaspianCask', 'selectCaspianCask', 'switchCask'], [id]);
    }

    function checkForUpdates() {
      if (has('checkForAppUpdates')) {
        return call('checkForAppUpdates', true);
      }
      return call('checkForUpdates');
    }

    function downloadUpdate(url, fileName) {
      if (has('downloadAndInstallUpdate')) {
        return call('downloadAndInstallUpdate', url, fileName || 'caspian-flow-update.apk');
      }
      return call('downloadUpdate', url);
    }

    function syncPrunerSettings(limit, mode, enabled) {
      if (has('applyPruningSettings')) {
        return call('applyPruningSettings', Number(limit), String(mode || 'sliding_window'), !!enabled);
      }
      return call('syncPrunerSettings', Number(limit), String(mode || 'sliding_window'), !!enabled);
    }

    function convertTempChat() {
      if (has('convertTempChat')) {
        return call('convertTempChat');
      }
      return call('exportConversation', 'convert');
    }

    function exportChat(fmt) {
      if (has('exportChat')) return call('exportChat', fmt);
      if (has('exportConversation')) return call('exportConversation', fmt);
      return call('exportCurrentTab', fmt);
    }

    function copyTranscript() {
      if (has('copyTranscript')) return call('copyTranscript');
      return call('exportConversation', 'copy');
    }

    return {
      isAvailable: isAvailable,
      has: has,
      call: call,
      getAppVersion: getAppVersion,
      saveSetting: saveSetting,
      getSetting: getSetting,
      setMasterSfxMuted: setMasterSfxMuted,
      playAssetSound: playAssetSound,
      getOpenTabs: getOpenTabs,
      switchToTab: switchToTab,
      closeTab: closeTab,
      createNewTab: createNewTab,
      getTabGroups: getTabGroups,
      createTabGroup: createTabGroup,
      deleteTabGroup: deleteTabGroup,
      assignTabToGroup: assignTabToGroup,
      toggleTabGroupCollapse: toggleTabGroupCollapse,
      undoCloseTab: undoCloseTab,
      getUndoStackCount: getUndoStackCount,
      getWaveguardEnabled: getWaveguardEnabled,
      setWaveguardEnabled: setWaveguardEnabled,
      getWaveguardStats: getWaveguardStats,
      getWaveguardWhitelist: getWaveguardWhitelist,
      addWaveguardWhitelist: addWaveguardWhitelist,
      removeWaveguardWhitelist: removeWaveguardWhitelist,
      getCasks: getCasks,
      createCask: createCask,
      deleteCask: deleteCask,
      switchCask: switchCask,
      checkForUpdates: checkForUpdates,
      downloadUpdate: downloadUpdate,
      syncPrunerSettings: syncPrunerSettings,
      convertTempChat: convertTempChat,
      exportChat: exportChat,
      copyTranscript: copyTranscript
    };
  }

  return {
    createBridgeClient: createBridgeClient
  };
});
