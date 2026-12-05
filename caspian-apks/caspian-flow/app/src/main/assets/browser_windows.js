(() => {
  'use strict';

  for (const titlebar of document.querySelectorAll('.browser-float-titlebar')) {
    const card = titlebar.closest('.browser-float-card');
    const backdrop = card.closest('.browser-float-overlay');
    const close = titlebar.querySelector('.browser-float-close');
    if (close.dataset.windowClose) {
      close.addEventListener('click', () => document.getElementById(close.dataset.windowClose)?.click());
    }
    backdrop.addEventListener('click', event => {
      if (event.target !== backdrop) return;
      event.stopPropagation();
      close.click();
    });
    let start = null;
    titlebar.addEventListener('pointerdown', event => {
      if (!event.isPrimary || event.button !== 0 || event.target.closest('button')) return;
      start = { id: event.pointerId, x: event.clientX, y: event.clientY };
      titlebar.setPointerCapture(event.pointerId);
    });
    titlebar.addEventListener('pointermove', event => {
      if (!start || start.id !== event.pointerId) return;
      const y = event.clientY - start.y;
      const sideways = Math.abs(event.clientX - start.x);
      if (!document.body.classList.contains('browser-reduce-motion') && !matchMedia('(prefers-reduced-motion: reduce)').matches) {
        card.style.setProperty('--floating-window-pull', y > sideways ? `${Math.min(80, y)}px` : '0px');
      }
    });
    for (const type of ['pointerup', 'pointercancel', 'lostpointercapture']) {
      titlebar.addEventListener(type, event => {
        if (!start || start.id !== event.pointerId) return;
        const down = event.clientY - start.y;
        const sideways = Math.abs(event.clientX - start.x);
        start = null;
        card.style.removeProperty('--floating-window-pull');
        if (type === 'pointerup' && down > 54 && down > sideways * 1.3) close.click();
      });
    }
  }

  window.closeBrowserFloatingWindow = () => {
    const bottomSheet = document.getElementById('bottom-sheet');
    if (bottomSheet && bottomSheet.dataset.pushView === 'casks') {
      window.closeControlCasksModal?.();
      return true;
    }
    if (bottomSheet && bottomSheet.dataset.pushView === 'downloads'
        && document.body.dataset.browserDestination === 'downloads') {
      window.showBrowserDestination?.('sheet');
      return true;
    }
    const visible = Array.from(document.querySelectorAll('.browser-float-overlay'))
      .filter(backdrop => backdrop.getClientRects().length > 0)
      .sort((first, second) => Number(getComputedStyle(second).zIndex) - Number(getComputedStyle(first).zIndex));
    const close = visible[0]?.querySelector('.browser-float-close');
    if (!close) return false;
    close.click();
    return true;
  };

  window.renderBrowserCasks = (list, casks, activeId, select, remove, allowActiveDelete) => {
    list.replaceChildren();
    for (const cask of casks) {
      const active = cask.id === activeId;
      const row = document.createElement('div');
      row.className = active ? 'browser-cask-row current' : 'browser-cask-row';
      const choice = document.createElement('button');
      choice.type = 'button';
      choice.className = 'browser-cask-select';
      choice.disabled = active;
      choice.setAttribute('aria-label', active ? `${cask.name}, current Cask` : `Switch to ${cask.name}`);
      const icon = document.createElement('span');
      icon.className = 'browser-cask-icon';
      icon.textContent = cask.icon || '🌊';
      const name = document.createElement('span');
      name.className = 'browser-cask-name';
      name.textContent = cask.name;
      const state = document.createElement('span');
      state.className = 'browser-cask-state';
      state.textContent = active ? '✓ Current' : '›';
      choice.append(icon, name, state);
      choice.addEventListener('click', () => select(cask.id));
      row.append(choice);
      if (remove && !cask.isDefault && (allowActiveDelete || !active)) {
        const deleteButton = document.createElement('button');
        deleteButton.type = 'button';
        deleteButton.className = 'browser-float-close browser-cask-delete';
        deleteButton.textContent = '×';
        deleteButton.setAttribute('aria-label', `Delete ${cask.name}`);
        deleteButton.addEventListener('click', () => remove(cask.id));
        row.append(deleteButton);
      }
      list.append(row);
    }
  };
})();
