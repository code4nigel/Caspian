/**
 * engine.js — Control Sheet Engine & Version Hydration module.
 * Coordinates dynamic app version hydration, pruner sync, and temporary chat actions.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  if (root) {
    root.CaspianControl = root.CaspianControl || {};
    root.CaspianControl.createEngineModule = api.createEngineModule;
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  function createEngineModule(deps) {
    const options = deps || {};
    const bridgeClient = options.bridgeClient || null;
    const doc = options.document !== undefined
      ? options.document
      : (typeof document !== 'undefined' ? document : null);

    const state = {
      appVersion: '',
      limit: 5,
      mode: 'sliding_window',
      prunerEnabled: true,
      tempSaverEnabled: true,
      lastExportFormat: null
    };

    function formatVersionLabel(version) {
      const clean = String(version || '').trim();
      if (!clean) return '';
      return clean.charAt(0).toUpperCase() === 'V' ? clean : ('V' + clean);
    }

    function hydrateAppVersion() {
      const raw = bridgeClient && typeof bridgeClient.getAppVersion === 'function'
        ? bridgeClient.getAppVersion()
        : '';
      const clean = String(raw || '').trim();
      if (!clean) return '';

      state.appVersion = clean;
      const vLabel = formatVersionLabel(clean);

      if (doc) {
        if (typeof doc.querySelectorAll === 'function') {
          const tags = doc.querySelectorAll('.sheet-brand-tag');
          if (tags && typeof tags.forEach === 'function') {
            tags.forEach(function (el) {
              el.textContent = vLabel;
            });
          } else if (tags && tags.length) {
            for (let i = 0; i < tags.length; i++) {
              tags[i].textContent = vLabel;
            }
          }
        }
        if (typeof doc.getElementById === 'function') {
          const statusSub = doc.getElementById('updater-status-sub');
          if (statusSub) {
            const existing = String(statusSub.textContent || '');
            const bulletIdx = existing.indexOf('•');
            const suffix = bulletIdx !== -1 ? existing.slice(bulletIdx) : '• Direct in-app GitHub updater.';
            statusSub.textContent = 'Current: ' + vLabel + ' ' + suffix;
          }
        }
      }

      return clean;
    }

    function syncPrunerSettingsFromNative(limit, mode, enabled) {
      if (limit !== undefined && limit !== null && !Number.isNaN(Number(limit))) {
        state.limit = Number(limit);
      }
      if (mode !== undefined && mode !== null && String(mode).trim()) {
        state.mode = String(mode).trim();
      }
      if (enabled !== undefined && enabled !== null) {
        state.prunerEnabled = enabled === true || enabled === 'true';
      }

      if (doc && typeof doc.getElementById === 'function') {
        const badge = doc.getElementById('active-limit-badge');
        if (badge) {
          badge.textContent = state.limit >= 9999
            ? '∞ All'
            : (state.limit + ' ' + (state.limit === 1 ? 'Message' : 'Messages'));
        }
        const toggleBtn = doc.getElementById('toggle-chat-limit-btn');
        if (toggleBtn) {
          toggleBtn.textContent = state.prunerEnabled ? 'ON' : 'OFF';
          if (typeof toggleBtn.setAttribute === 'function') {
            toggleBtn.setAttribute('aria-pressed', String(state.prunerEnabled));
          }
          toggleBtn.className = state.prunerEnabled ? 'oneui-pill-btn primary' : 'oneui-pill-btn secondary';
        }
        const statusDot = doc.getElementById('status-dot');
        if (statusDot && statusDot.classList && typeof statusDot.classList.toggle === 'function') {
          statusDot.classList.toggle('active', state.prunerEnabled);
        }
      }

      return getState();
    }

    function setTempSaverEnabled(enabled) {
      state.tempSaverEnabled = !!enabled;
      if (bridgeClient && typeof bridgeClient.saveSetting === 'function') {
        bridgeClient.saveSetting('temp_saver_enabled', state.tempSaverEnabled ? 'true' : 'false');
      }
      if (doc && typeof doc.getElementById === 'function') {
        const btn = doc.getElementById('toggle-temp-saver-btn');
        if (btn) {
          btn.textContent = state.tempSaverEnabled ? 'ON' : 'OFF';
        }
        const dot = doc.getElementById('ts-status-dot');
        if (dot && dot.classList && typeof dot.classList.toggle === 'function') {
          dot.classList.toggle('active', state.tempSaverEnabled);
        }
      }
      return state.tempSaverEnabled;
    }

    function convertTempChat() {
      if (!bridgeClient || typeof bridgeClient.convertTempChat !== 'function') return false;
      bridgeClient.convertTempChat();
      return true;
    }

    function exportChat(fmt) {
      const format = String(fmt || 'md').trim();
      state.lastExportFormat = format;
      if (!bridgeClient || typeof bridgeClient.exportChat !== 'function') return false;
      bridgeClient.exportChat(format);
      return true;
    }

    function copyTranscript() {
      if (!bridgeClient || typeof bridgeClient.copyTranscript !== 'function') return false;
      bridgeClient.copyTranscript();
      return true;
    }

    function getState() {
      return Object.assign({}, state);
    }

    return {
      hydrateAppVersion: hydrateAppVersion,
      syncPrunerSettingsFromNative: syncPrunerSettingsFromNative,
      setTempSaverEnabled: setTempSaverEnabled,
      convertTempChat: convertTempChat,
      exportChat: exportChat,
      copyTranscript: copyTranscript,
      getState: getState
    };
  }

  return {
    createEngineModule: createEngineModule
  };
});
