/**
 * waveguard.js — Control Sheet Waveguard Ad-Block & Whitelist module.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  if (root) {
    root.CaspianControl = root.CaspianControl || {};
    root.CaspianControl.createWaveguardModule = api.createWaveguardModule;
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  function parseObjectSafe(val) {
    if (val && typeof val === 'object' && !Array.isArray(val)) return val;
    if (typeof val !== 'string' || !val.trim()) return {};
    try {
      const parsed = JSON.parse(val);
      return parsed && typeof parsed === 'object' ? parsed : {};
    } catch (_) {
      return {};
    }
  }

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

  function createWaveguardModule(deps) {
    const options = deps || {};
    const bridgeClient = options.bridgeClient || null;
    const doc = options.document !== undefined
      ? options.document
      : (typeof document !== 'undefined' ? document : null);

    const state = {
      enabled: true,
      stats: { totalBlocked: 0, ruleCount: 0 },
      whitelist: []
    };

    function syncWaveguardUI() {
      if (bridgeClient) {
        if (typeof bridgeClient.getWaveguardStats === 'function') {
          state.stats = parseObjectSafe(bridgeClient.getWaveguardStats());
        }
        if (typeof bridgeClient.getWaveguardEnabled === 'function') {
          state.enabled = !!bridgeClient.getWaveguardEnabled();
        }
        if (typeof bridgeClient.getWaveguardWhitelist === 'function') {
          state.whitelist = parseArraySafe(bridgeClient.getWaveguardWhitelist());
        }
      }

      if (doc && typeof doc.getElementById === 'function') {
        const totalBadge = doc.getElementById('waveguard-total-badge');
        if (totalBadge) {
          totalBadge.textContent = (state.stats.totalBlocked || 0) + ' Blocked';
        }
        const chkTrackers = doc.getElementById('chk-waveguard-trackers');
        if (chkTrackers) {
          chkTrackers.checked = !!state.enabled;
        }
      }

      return getState();
    }

    function setEnabled(enabled) {
      state.enabled = !!enabled;
      if (bridgeClient && typeof bridgeClient.setWaveguardEnabled === 'function') {
        bridgeClient.setWaveguardEnabled(state.enabled);
      }
      if (doc && typeof doc.getElementById === 'function') {
        const chkTrackers = doc.getElementById('chk-waveguard-trackers');
        if (chkTrackers) {
          chkTrackers.checked = state.enabled;
        }
      }
      return state.enabled;
    }

    function addWhitelist(domain) {
      const clean = String(domain || '').trim().toLowerCase();
      if (!clean) return state.whitelist.slice();
      if (bridgeClient && typeof bridgeClient.addWaveguardWhitelist === 'function') {
        state.whitelist = parseArraySafe(bridgeClient.addWaveguardWhitelist(clean));
      } else if (state.whitelist.indexOf(clean) === -1) {
        state.whitelist.push(clean);
      }
      return state.whitelist.slice();
    }

    function removeWhitelist(domain) {
      const clean = String(domain || '').trim().toLowerCase();
      if (bridgeClient && typeof bridgeClient.removeWaveguardWhitelist === 'function') {
        state.whitelist = parseArraySafe(bridgeClient.removeWaveguardWhitelist(clean));
      } else {
        state.whitelist = state.whitelist.filter(function (d) { return String(d).toLowerCase() !== clean; });
      }
      return state.whitelist.slice();
    }

    function getState() {
      return {
        enabled: state.enabled,
        stats: Object.assign({}, state.stats),
        whitelist: state.whitelist.slice()
      };
    }

    return {
      syncWaveguardUI: syncWaveguardUI,
      setEnabled: setEnabled,
      addWhitelist: addWhitelist,
      removeWhitelist: removeWhitelist,
      getState: getState
    };
  }

  return {
    createWaveguardModule: createWaveguardModule
  };
});
