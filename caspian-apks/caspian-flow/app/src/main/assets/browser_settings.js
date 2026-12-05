(() => {
  const byId = id => document.getElementById(id);
  const pageHeader = byId('browser-page-header');
  const title = byId('browser-page-title');
  const settings = byId('tab-pane-settings');
  const downloads = byId('caspian-downloads-modal');
  const query = byId('settings-search-input');
  const empty = byId('settings-search-empty');
  const bottomSheet = byId('bottom-sheet');
  const sectionButtons = [...settings.querySelectorAll('[data-section]')];
  const primaryPicker = byId('browser-primary-picker');
  const secondaryPicker = byId('browser-secondary-picker');
  let destination = 'sheet';
  let sheetTab = 'engine';
  let selectedSection = 'appearance';

  const bridgeCall = (method, ...args) => {
    const bridge = window.CaspianBridge;
    if (typeof bridge?.[method] !== 'function') return false;
    bridge[method](...args);
    return true;
  };

  window.setBrowserChrome = (...palette) => {
    ['background', 'surface', 'raised', 'outline', 'text', 'muted', 'accent', 'primary', 'secondary', 'tint', 'on-tint'].forEach((token, index) => {
      document.documentElement.style.setProperty(`--browser-${token}`, palette[index]);
    });
    updatePaletteControls(palette[7], palette[8]);
  };

  function updatePaletteControls(start, end) {
    primaryPicker.value = start;
    secondaryPicker.value = end;
    for (const button of settings.querySelectorAll('.palette-swatches .preset-btn')) {
      const first = button.style.getPropertyValue('--swatch-a').trim();
      const last = button.style.getPropertyValue('--swatch-b').trim();
      const selected = first === start.toLowerCase() && last === end.toLowerCase();
      button.classList.toggle('active', selected);
      button.setAttribute('aria-pressed', String(selected));
    }
  }

  window.previewBrowserPalette = (start, end) => {
    document.documentElement.style.setProperty('--browser-primary', start);
    document.documentElement.style.setProperty('--browser-secondary', end);
    updatePaletteControls(start, end);
  };

  window.previewBrowserPalette(localStorage.getItem('theme_start_color') || '#a997ff',
    localStorage.getItem('theme_end_color') || '#553fc0');
  for (const picker of [primaryPicker, secondaryPicker]) {
    picker.addEventListener('input', () => window.applyBrowserPalette(primaryPicker.value, secondaryPicker.value));
  }

  const preferences = [
    { id: 'browser-search-engine', get: 'getDefaultSearchEngine', set: 'setSearchEngine', fallback: 'Google' },
    { id: 'browser-gestures', get: 'getBrowserGesturesEnabled', set: 'setBrowserGesturesEnabled', fallback: true },
    { id: 'browser-reduce-motion', get: 'getBrowserReduceMotion', set: 'setBrowserReduceMotion', fallback: false }
  ];

  function refreshPreferences() {
    for (const { id, get, fallback } of preferences) {
      const input = byId(id);
      const bridge = window.CaspianBridge;
      const value = typeof bridge?.[get] === 'function' ? bridge[get]() : fallback;
      if (input.type === 'checkbox') input.checked = value;
      else input.value = value;
    }
    document.body.classList.toggle('browser-reduce-motion', byId('browser-reduce-motion').checked);
    updateAppearanceMode();
  }

  function updateAppearanceMode() {
    const dark = document.documentElement.dataset.theme !== 'light';
    for (const [id, selected] of [['theme-btn-dark', dark], ['theme-btn-light', !dark]]) {
      byId(id).classList.toggle('active', selected);
      byId(id).setAttribute('aria-pressed', String(selected));
    }
  }

  new MutationObserver(updateAppearanceMode).observe(document.documentElement, {attributes: true, attributeFilter: ['data-theme']});

  for (const { id, set } of preferences) {
    const input = byId(id);
    input.addEventListener('change', () => {
      bridgeCall(set, input.type === 'checkbox' ? input.checked : input.value);
      if (id === 'browser-reduce-motion') document.body.classList.toggle('browser-reduce-motion', input.checked);
    });
  }

  function filterSettings() {
    const terms = query.value.toLowerCase().trim().split(/\s+/).filter(Boolean);
    let matches = 0;
    for (const section of settings.children) {
      if (section === empty || section.contains(query) || section.classList.contains('settings-sections')) continue;
      const rows = [...section.querySelectorAll('.browser-setting-row')];
      const heading = section.querySelector('h2')?.textContent ?? '';
      for (const row of rows) row.hidden = !matchesTerms(heading + ' ' + row.textContent, terms);
      section.hidden = terms.length
        ? (rows.length ? rows.every(row => row.hidden) : !matchesTerms(section.textContent, terms))
        : (section.dataset.settingsSection || 'advanced') !== selectedSection;
      if (!section.hidden) matches++;
    }
    empty.hidden = matches > 0;
  }

  function matchesTerms(text, terms) {
    const normalized = text.toLowerCase().replace(/\s+/g, ' ');
    return terms.every(term => normalized.includes(term));
  }

  query.addEventListener('input', filterSettings);
  window.selectBrowserSettingsSection = (section) => {
    if (!sectionButtons.some(button => button.dataset.section === section)) return;
    selectedSection = section;
    query.value = '';
    sectionButtons.forEach(button => button.setAttribute('aria-pressed', String(button.dataset.section === section)));
    filterSettings();
  };
  sectionButtons.forEach(button => button.addEventListener('click', () => {
    window.selectBrowserSettingsSection(button.dataset.section);
  }));

  window.refreshBrowserSettings = () => {
    refreshPreferences();
    filterSettings();
  };

  const casksPush = byId('control-casks-modal');
  const pushTitle = byId('sheet-push-title');

  window.showBrowserDestination = (next, tab = '') => {
    if (destination === 'sheet') {
      sheetTab = document.querySelector('.tab-nav-btn.active')?.dataset.tab || sheetTab;
    }
    destination = next;
    document.body.dataset.browserDestination = next;
    const showingDownloads = next === 'downloads';
    if (pageHeader) pageHeader.hidden = true;
    if (casksPush) {
      casksPush.classList.remove('push-active');
      casksPush.style.display = 'none';
    }
    if (downloads) {
      downloads.style.display = showingDownloads ? 'block' : 'none';
      downloads.classList.toggle('push-active', showingDownloads);
    }
    bottomSheet.dataset.pushView = showingDownloads ? 'downloads' : 'root';
    refreshPreferences();

    if (showingDownloads) {
      if (pushTitle) pushTitle.textContent = 'Downloads';
      bottomSheet.scrollTop = 0;
      window.refreshBrowserDownloads?.();
      return;
    }

    const focusId = tab === 'waveguard' ? 'chk-waveguard-trackers' : tab === 'chat' ? 'chat-limit-tuning' : '';
    const target = focusId ? 'engine' : tab || sheetTab;
    const current = document.querySelector('.tab-nav-btn.active')?.dataset.tab;
    window.switchToTab?.(target, true);
    if (tab && target !== current) bottomSheet.scrollTop = 0;
    window.refreshBrowserSheet?.();
    if (target === 'settings') window.refreshBrowserSettings();
    if (focusId) requestAnimationFrame(() => byId(focusId)?.scrollIntoView({ block: 'center' }));
  };

  window.openDownloadsModal = () => {
    if (destination === 'sheet') {
      window.showBrowserDestination('downloads');
      return;
    }
    if (!bridgeCall('openBrowserDownloads')) window.showBrowserDestination('downloads');
  };
  window.backFromBrowserDestination = () => {
    if (bottomSheet.dataset.pushView === 'casks') {
      window.closeControlCasksModal?.();
      return;
    }
    if (!bridgeCall('backFromBrowserPanel') && destination === 'downloads') window.showBrowserDestination('sheet');
  };
  byId('sheet-push-back')?.addEventListener('click', window.backFromBrowserDestination);
  byId('sheet-push-close')?.addEventListener('click', () => {
    if (!bridgeCall('backFromBrowserPanel')) window.showBrowserDestination('sheet');
  });

  const openTool = tool => {
    if (!bridgeCall('openBrowserTool', tool)) window.showBrowserDestination('sheet', tool);
  };
  byId('browser-page-back').addEventListener('click', window.backFromBrowserDestination);
  document.addEventListener('click', event => {
    if (event.target === document.body || event.target === document.documentElement) {
      window.backFromBrowserDestination();
    }
  });

  let pull = null;
  pageHeader.addEventListener('pointerdown', event => {
    if (!event.isPrimary || event.button !== 0 || event.target.closest('button')) return;
    pull = {id: event.pointerId, x: event.clientX, y: event.clientY};
    pageHeader.setPointerCapture(event.pointerId);
    document.body.classList.add('browser-window-dragging');
  });
  pageHeader.addEventListener('pointermove', event => {
    if (!pull || event.pointerId !== pull.id) return;
    const dy = Math.max(0, event.clientY - pull.y);
    const dx = Math.abs(event.clientX - pull.x);
    const offset = dy > dx ? Math.min(90, dy * .68) : 0;
    if (!document.body.classList.contains('browser-reduce-motion') && !matchMedia('(prefers-reduced-motion: reduce)').matches) {
      document.body.style.setProperty('--browser-window-pull', `${offset}px`);
    }
  });
  function finishPull(event) {
    if (!pull || event.pointerId !== pull.id) return;
    const dy = event.clientY - pull.y;
    const dx = Math.abs(event.clientX - pull.x);
    pull = null;
    document.body.classList.remove('browser-window-dragging');
    document.body.style.removeProperty('--browser-window-pull');
    if (event.type === 'pointerup' && dy >= 72 && dy > dx * 1.3) window.backFromBrowserDestination();
  }
  pageHeader.addEventListener('pointerup', finishPull);
  pageHeader.addEventListener('pointercancel', finishPull);
  pageHeader.addEventListener('lostpointercapture', finishPull);
  byId('close-sheet-window').addEventListener('click', window.backFromBrowserDestination);
  byId('browser-sheet-downloads').addEventListener('click', window.openDownloadsModal);
  byId('browser-settings-downloads').addEventListener('click', window.openDownloadsModal);
  byId('browser-open-firefox').addEventListener('click', () => bridgeCall('openFirefoxBrowser'));
  byId('browser-settings-casks').addEventListener('click', () => window.openControlCasksModal?.());
  byId('browser-settings-shield').addEventListener('click', () => openTool('waveguard'));
  byId('settings-chat-performance').addEventListener('click', () => openTool('chat'));
})();
