import test from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const __dirname = path.dirname(fileURLToPath(import.meta.url));
const controlDir = path.resolve(__dirname, '../../main/assets/control');

const { createBridgeClient } = require(path.join(controlDir, 'bridgeClient.js'));
const { createEngineModule } = require(path.join(controlDir, 'engine.js'));
const { createTabsModule } = require(path.join(controlDir, 'tabs.js'));
const { createWaveguardModule } = require(path.join(controlDir, 'waveguard.js'));
const { createCasksModule } = require(path.join(controlDir, 'casks.js'));
const { createUpdaterModule } = require(path.join(controlDir, 'updater.js'));

function createMockDocument(initialElements = {}) {
  const byId = {};
  for (const [id, el] of Object.entries(initialElements)) {
    byId[id] = {
      textContent: '',
      className: '',
      checked: false,
      disabled: false,
      attributes: {},
      classList: {
        classes: new Set(),
        toggle(cls, force) {
          if (force === undefined) {
            if (this.classes.has(cls)) this.classes.delete(cls);
            else this.classes.add(cls);
          } else if (force) {
            this.classes.add(cls);
          } else {
            this.classes.delete(cls);
          }
        }
      },
      setAttribute(k, v) {
        this.attributes[k] = v;
      },
      ...el
    };
  }
  const brandTags = initialElements['.sheet-brand-tag'] || [{ textContent: 'V—' }];
  return {
    getElementById(id) {
      return byId[id] || null;
    },
    querySelectorAll(selector) {
      if (selector === '.sheet-brand-tag') return brandTags;
      return [];
    },
    _brandTags: brandTags
  };
}

test('bridgeClient handles missing or throwing native bridge safely', () => {
  const nullClient = createBridgeClient(null);
  assert.equal(nullClient.isAvailable(), false);
  assert.equal(nullClient.has('getAppVersion'), false);
  assert.equal(nullClient.getAppVersion(), '');
  assert.equal(nullClient.getSetting('foo', 'fallback'), 'fallback');
  assert.deepEqual(nullClient.getOpenTabs(), []);
  assert.deepEqual(nullClient.getCasks(), []);

  const throwingClient = createBridgeClient({
    getAppVersion() {
      throw new Error('bridge disconnected');
    }
  });
  assert.equal(throwingClient.isAvailable(), true);
  assert.equal(throwingClient.has('getAppVersion'), true);
  assert.equal(throwingClient.getAppVersion(), '');
});

test('bridgeClient delegates settings, version fallback, and commands', () => {
  const calls = [];
  const nativeBridge = {
    getAppVersionName: () => '1.3.57-BetaC',
    saveSetting: (k, v) => calls.push(['saveSetting', k, v]),
    getPref: (k, def) => (k === 'theme' ? 'dark' : def),
    setMasterSfxMuted: (m) => calls.push(['setMasterSfxMuted', m]),
    playAssetSound: (p) => calls.push(['playAssetSound', p])
  };
  const client = createBridgeClient(nativeBridge);
  assert.equal(client.getAppVersion(), '1.3.57-BetaC');
  client.saveSetting('density', 'compact');
  assert.equal(client.getSetting('theme', 'light'), 'dark');
  client.setMasterSfxMuted(true);
  client.playAssetSound('sfx/tap_main.mp3');

  assert.deepEqual(calls, [
    ['saveSetting', 'density', 'compact'],
    ['setMasterSfxMuted', true],
    ['playAssetSound', 'sfx/tap_main.mp3']
  ]);
});

test('engine module hydrates version dynamically and syncs pruner + chat actions', () => {
  const calls = [];
  const bridgeClient = createBridgeClient({
    getAppVersion: () => '1.3.56-BetaC',
    saveSetting: (k, v) => calls.push(['saveSetting', k, v]),
    exportConversation: (fmt) => calls.push(['exportConversation', fmt])
  });
  const doc = createMockDocument({
    'updater-status-sub': { textContent: 'Current: V— • Direct in-app GitHub updater.' },
    'active-limit-badge': { textContent: '5 Messages' },
    'toggle-chat-limit-btn': { textContent: 'ON' },
    'status-dot': {},
    'toggle-temp-saver-btn': { textContent: 'ON' },
    'ts-status-dot': {}
  });

  const engine = createEngineModule({ bridgeClient, document: doc });
  const version = engine.hydrateAppVersion();
  assert.equal(version, '1.3.56-BetaC');
  assert.equal(doc._brandTags[0].textContent, 'V1.3.56-BetaC');
  assert.equal(
    doc.getElementById('updater-status-sub').textContent,
    'Current: V1.3.56-BetaC • Direct in-app GitHub updater.'
  );

  engine.syncPrunerSettingsFromNative(10, 'tail', false);
  assert.equal(doc.getElementById('active-limit-badge').textContent, '10 Messages');
  assert.equal(doc.getElementById('toggle-chat-limit-btn').textContent, 'OFF');
  assert.equal(engine.getState().mode, 'tail');
  assert.equal(engine.getState().prunerEnabled, false);

  assert.equal(engine.setTempSaverEnabled(false), false);
  assert.equal(engine.convertTempChat(), true);
  assert.equal(engine.exportChat('md'), true);
  assert.equal(engine.copyTranscript(), true);
  assert.deepEqual(calls, [
    ['saveSetting', 'temp_saver_enabled', 'false'],
    ['exportConversation', 'convert'],
    ['exportConversation', 'md'],
    ['exportConversation', 'copy']
  ]);
});

test('tabs module manages open tabs, groups, undo state, and favicons', () => {
  const prefs = {
    caspian_tab_groups: JSON.stringify([{ id: 'g1', name: 'Work', color: '#0A84FF', collapsed: false, tabIds: [1] }])
  };
  let undoAvailable = true;
  const openTabsList = [
    { id: 1, title: 'ChatGPT', url: 'https://chatgpt.com' },
    { id: 2, title: 'Claude', url: 'https://claude.ai' }
  ];
  const calls = [];
  const bridgeClient = createBridgeClient({
    getOpenTabs: () => JSON.stringify(openTabsList),
    switchTab: (id) => calls.push(['switchTab', id]),
    closeTab: (id) => calls.push(['closeTab', id]),
    openNewTab: (url) => calls.push(['openNewTab', url]),
    getPref: (k, def) => (prefs[k] !== undefined ? prefs[k] : def),
    savePref: (k, v) => {
      prefs[k] = v;
    },
    hasClosedTabsToUndo: () => undoAvailable,
    restoreLastClosedTab: () => {
      calls.push(['restoreLastClosedTab']);
      undoAvailable = false;
    }
  });
  const doc = createMockDocument({
    'undo-close-tab-btn': { disabled: true }
  });

  const tabs = createTabsModule({ bridgeClient, document: doc });
  assert.equal(tabs.getOpenTabs().length, 2);
  assert.equal(tabs.reloadTabGroups().length, 1);

  const created = tabs.createGroup('Research', '#30D158');
  assert.ok(created && created.id);
  assert.equal(tabs.getState().tabGroups.length, 2);

  tabs.assignTab(2, created.id);
  const assigned = tabs.getState().tabGroups.find((g) => g.id === created.id);
  assert.deepEqual(assigned.tabIds, [2]);

  tabs.toggleCollapse(created.id);
  assert.equal(tabs.getState().tabGroups.find((g) => g.id === created.id).collapsed, true);

  tabs.onTabFaviconReceived(2, 'data:image/png;base64,AAA');
  assert.equal(tabs.getState().favicons['2'], 'data:image/png;base64,AAA');

  assert.equal(tabs.updateUndoButtonState(), 1);
  assert.equal(doc.getElementById('undo-close-tab-btn').disabled, false);

  assert.equal(tabs.undoCloseTab(), true);
  assert.equal(doc.getElementById('undo-close-tab-btn').disabled, true);

  tabs.switchTab(2);
  tabs.closeTab(1);
  tabs.createTab('https://example.com');
  assert.equal(tabs.getState().openTabs.length, 1);
  tabs.deleteGroup('g1');
  assert.equal(tabs.getState().tabGroups.length, 1);
});

test('waveguard module syncs stats, toggle state, and whitelist', () => {
  let waveguardEnabled = true;
  let whitelist = ['example.com'];
  const bridgeClient = createBridgeClient({
    getWaveguardStats: () => JSON.stringify({ globalEnabled: waveguardEnabled, totalBlocked: 42, ruleCount: 300 }),
    setWaveguardSetting: (key, val) => {
      if (key === 'global') waveguardEnabled = !!val;
    },
    getPref: (k, def) => (k === 'waveguard_whitelist' ? JSON.stringify(whitelist) : def),
    saveSetting: (k, v) => {
      if (k === 'waveguard_whitelist') whitelist = JSON.parse(v);
    }
  });
  const doc = createMockDocument({
    'waveguard-total-badge': { textContent: '0 Blocked' },
    'chk-waveguard-trackers': { checked: false }
  });

  const wg = createWaveguardModule({ bridgeClient, document: doc });
  const synced = wg.syncWaveguardUI();
  assert.equal(synced.enabled, true);
  assert.equal(synced.stats.totalBlocked, 42);
  assert.equal(doc.getElementById('waveguard-total-badge').textContent, '42 Blocked');
  assert.equal(doc.getElementById('chk-waveguard-trackers').checked, true);

  wg.setEnabled(false);
  assert.equal(waveguardEnabled, false);
  assert.equal(wg.addWhitelist('docs.google.com').includes('docs.google.com'), true);
  assert.equal(wg.removeWhitelist('example.com').includes('example.com'), false);
});

test('casks module refreshes, switches, creates, and deletes casks', () => {
  let casksStore = [
    { id: 'default', name: 'Personal', icon: '🌊', active: true },
    { id: 'work', name: 'Work', icon: '💼', active: false }
  ];
  const bridgeClient = createBridgeClient({
    getCaspianCasksJson: () => JSON.stringify(casksStore),
    createCaspianCask: (name, icon) => {
      casksStore.push({ id: 'custom_1', name, icon, active: false });
      return true;
    },
    switchCaspianCask: (id) => {
      casksStore = casksStore.map((c) => ({ ...c, active: c.id === id }));
      return true;
    },
    deleteCaspianCask: (id) => {
      casksStore = casksStore.filter((c) => c.id !== id);
      return true;
    }
  });
  const doc = createMockDocument({
    'header-cask-icon': { textContent: '🌊' }
  });

  const casks = createCasksModule({ bridgeClient, document: doc });
  const initial = casks.refreshCasks();
  assert.equal(initial.casks.length, 2);
  assert.equal(initial.activeCaskId, 'default');

  assert.equal(casks.createCask('Research', '🔬'), true);
  assert.equal(casks.getState().casks.length, 3);

  assert.equal(casks.switchCask('work'), true);
  assert.equal(casks.getState().activeIcon, '💼');

  casks.onCaspianCasksUpdated(JSON.stringify([{ id: 'work', name: 'Work', icon: '💼', active: true }]));
  assert.equal(doc.getElementById('header-cask-icon').textContent, '💼');
  assert.equal(casks.deleteCask('work'), true);
  assert.equal(casks.getState().casks.length, 0);
});

test('updater module handles check, progress, completion, and errors', () => {
  const calls = [];
  const bridgeClient = createBridgeClient({
    getAppVersion: () => '1.3.56-BetaC',
    checkForAppUpdates: (manual) => calls.push(['checkForAppUpdates', manual]),
    downloadAndInstallUpdate: (url, name) => calls.push(['downloadAndInstallUpdate', url, name])
  });
  const doc = createMockDocument({
    'updater-status-sub': { textContent: '' },
    'update-progress-text': { textContent: '' }
  });

  const updater = createUpdaterModule({ bridgeClient, document: doc });
  assert.equal(updater.checkForUpdates(), true);
  assert.equal(updater.getState().status, 'CHECKING');

  updater.onUpdateCheckResult({
    hasUpdate: true,
    cleanVersion: '1.3.57-BetaC',
    apkDownloadUrl: 'https://example.com/flow.apk'
  });
  assert.equal(updater.getState().status, 'AVAILABLE');
  assert.match(doc.getElementById('updater-status-sub').textContent, /1\.3\.57-BetaC/);

  assert.equal(updater.downloadUpdate(), true);
  updater.onUpdateDownloadProgress(55, 5500, 10000);
  assert.equal(updater.getState().progressPercent, 55);

  updater.onUpdateDownloadComplete(true);
  assert.equal(updater.getState().status, 'DOWNLOADED');
  assert.equal(doc.getElementById('update-progress-text').textContent, 'Download complete! Prompting installer...');

  updater.onUpdateCheckError('Timeout');
  assert.equal(updater.getState().status, 'ERROR');
  assert.equal(updater.getState().lastError, 'Timeout');

  assert.deepEqual(calls, [
    ['checkForAppUpdates', true],
    ['downloadAndInstallUpdate', 'https://example.com/flow.apk', 'caspian-flow-update.apk']
  ]);
});
