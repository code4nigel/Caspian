/**
 * updater.js — Control Sheet GitHub In-App Updater state & callbacks module.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  if (root) {
    root.CaspianControl = root.CaspianControl || {};
    root.CaspianControl.createUpdaterModule = api.createUpdaterModule;
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  function createUpdaterModule(deps) {
    const options = deps || {};
    const bridgeClient = options.bridgeClient || null;
    const doc = options.document !== undefined
      ? options.document
      : (typeof document !== 'undefined' ? document : null);

    const state = {
      status: 'IDLE', // IDLE | CHECKING | AVAILABLE | UP_TO_DATE | ERROR | DOWNLOADING | DOWNLOADED
      latestInfo: null,
      progressPercent: 0,
      downloadedBytes: 0,
      totalBytes: 0,
      lastError: null
    };

    function setStatusSub(text) {
      if (doc && typeof doc.getElementById === 'function') {
        const sub = doc.getElementById('updater-status-sub');
        if (sub) sub.textContent = text;
      }
    }

    function checkForUpdates() {
      state.status = 'CHECKING';
      state.lastError = null;
      if (!bridgeClient || typeof bridgeClient.checkForUpdates !== 'function') {
        return false;
      }
      bridgeClient.checkForUpdates();
      return true;
    }

    function downloadUpdate(url, fileName) {
      const targetUrl = url || (state.latestInfo && state.latestInfo.apkDownloadUrl) || '';
      if (!targetUrl || !bridgeClient || typeof bridgeClient.downloadUpdate !== 'function') {
        return false;
      }
      state.status = 'DOWNLOADING';
      state.progressPercent = 0;
      bridgeClient.downloadUpdate(targetUrl, fileName);
      return true;
    }

    function onUpdateCheckResult(info) {
      state.latestInfo = info || null;
      state.lastError = null;
      if (info && info.hasUpdate) {
        state.status = 'AVAILABLE';
        setStatusSub('Update Available: v' + (info.cleanVersion || '') + ' • Tap to view notes & install.');
      } else {
        state.status = 'UP_TO_DATE';
        const ver = bridgeClient && typeof bridgeClient.getAppVersion === 'function'
          ? bridgeClient.getAppVersion()
          : '';
        setStatusSub(ver ? ('App is up to date (V' + ver + ')') : 'App is up to date');
      }
      return getState();
    }

    function onUpdateCheckError(msg) {
      state.status = 'ERROR';
      state.lastError = String(msg || 'Network error');
      setStatusSub('Update check failed: ' + state.lastError);
      return getState();
    }

    function onUpdateDownloadProgress(percent, downloadedBytes, totalBytes) {
      state.status = 'DOWNLOADING';
      state.progressPercent = typeof percent === 'number' && percent >= 0 ? percent : 0;
      state.downloadedBytes = typeof downloadedBytes === 'number' ? downloadedBytes : 0;
      state.totalBytes = typeof totalBytes === 'number' ? totalBytes : 0;
      return getState();
    }

    function onUpdateDownloadComplete(initiated) {
      state.status = 'DOWNLOADED';
      state.progressPercent = 100;
      if (doc && typeof doc.getElementById === 'function') {
        const textEl = doc.getElementById('update-progress-text');
        if (textEl) {
          textEl.textContent = initiated
            ? 'Download complete! Prompting installer...'
            : 'Download complete!';
        }
      }
      return getState();
    }

    function onUpdateDownloadError(err) {
      state.status = 'ERROR';
      state.lastError = String(err || 'Download failed');
      return getState();
    }

    function getState() {
      return Object.assign({}, state);
    }

    return {
      checkForUpdates: checkForUpdates,
      downloadUpdate: downloadUpdate,
      onUpdateCheckResult: onUpdateCheckResult,
      onUpdateCheckError: onUpdateCheckError,
      onUpdateDownloadProgress: onUpdateDownloadProgress,
      onUpdateDownloadComplete: onUpdateDownloadComplete,
      onUpdateDownloadError: onUpdateDownloadError,
      getState: getState
    };
  }

  return {
    createUpdaterModule: createUpdaterModule
  };
});
