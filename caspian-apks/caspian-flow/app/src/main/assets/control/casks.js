/**
 * casks.js — Control Sheet Caspian Casks (profiles/containers) module.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  if (root) {
    root.CaspianControl = root.CaspianControl || {};
    root.CaspianControl.createCasksModule = api.createCasksModule;
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  function normalizeCasksPayload(payload) {
    let parsed = payload;
    if (typeof payload === 'string') {
      if (!payload.trim()) return { casks: [], activeCaskId: null };
      try {
        parsed = JSON.parse(payload);
      } catch (_) {
        return { casks: [], activeCaskId: null };
      }
    }
    if (Array.isArray(parsed)) {
      const active = parsed.find(function (c) { return c && c.active; });
      return {
        casks: parsed.slice(),
        activeCaskId: active ? active.id : null
      };
    }
    if (parsed && typeof parsed === 'object') {
      const list = Array.isArray(parsed.casks) ? parsed.casks.slice() : [];
      const active = list.find(function (c) { return c && c.active; });
      return {
        casks: list,
        activeCaskId: parsed.activeCaskId || (active ? active.id : null)
      };
    }
    return { casks: [], activeCaskId: null };
  }

  function createCasksModule(deps) {
    const options = deps || {};
    const bridgeClient = options.bridgeClient || null;
    const doc = options.document !== undefined
      ? options.document
      : (typeof document !== 'undefined' ? document : null);

    const state = {
      casks: [],
      activeCaskId: null,
      activeIcon: '🌊'
    };

    function applyNormalized(normalized) {
      state.casks = normalized.casks;
      state.activeCaskId = normalized.activeCaskId;
      const active = state.casks.find(function (c) {
        return c && (c.id === state.activeCaskId || c.active);
      });
      if (active && active.icon) {
        state.activeIcon = active.icon;
      }
      if (doc && typeof doc.getElementById === 'function') {
        const iconEl = doc.getElementById('header-cask-icon');
        if (iconEl && state.activeIcon) {
          iconEl.textContent = state.activeIcon;
        }
      }
      return getState();
    }

    function refreshCasks() {
      if (!bridgeClient || typeof bridgeClient.getCasks !== 'function') {
        return getState();
      }
      const raw = bridgeClient.getCasks();
      return applyNormalized(normalizeCasksPayload(raw));
    }

    function onCaspianCasksUpdated(jsonStr) {
      return applyNormalized(normalizeCasksPayload(jsonStr));
    }

    function createCask(name, icon) {
      const cleanName = String(name || '').trim();
      if (!cleanName || !bridgeClient || typeof bridgeClient.createCask !== 'function') {
        return false;
      }
      bridgeClient.createCask(cleanName, icon || '🌊');
      refreshCasks();
      return true;
    }

    function deleteCask(id) {
      if (!id || !bridgeClient || typeof bridgeClient.deleteCask !== 'function') {
        return false;
      }
      bridgeClient.deleteCask(id);
      state.casks = state.casks.filter(function (c) { return c && c.id !== id; });
      return true;
    }

    function switchCask(id) {
      if (!id || !bridgeClient || typeof bridgeClient.switchCask !== 'function') {
        return false;
      }
      bridgeClient.switchCask(id);
      state.activeCaskId = id;
      const matched = state.casks.find(function (c) { return c && c.id === id; });
      if (matched && matched.icon) {
        state.activeIcon = matched.icon;
      }
      return true;
    }

    function getState() {
      return {
        casks: state.casks.slice(),
        activeCaskId: state.activeCaskId,
        activeIcon: state.activeIcon
      };
    }

    return {
      refreshCasks: refreshCasks,
      onCaspianCasksUpdated: onCaspianCasksUpdated,
      createCask: createCask,
      deleteCask: deleteCask,
      switchCask: switchCask,
      getState: getState
    };
  }

  return {
    createCasksModule: createCasksModule
  };
});
