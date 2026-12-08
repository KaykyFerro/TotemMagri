(function () {
  if (window.__magriKioskCleanupInstalled) return;
  window.__magriKioskCleanupInstalled = true;

  const hiddenAttr = 'data-magri-kiosk-hidden';
  const style = document.createElement('style');
  style.textContent = '[' + hiddenAttr + '="1"] {' +
    'display:none !important; visibility:hidden !important;' +
    'pointer-events:none !important; }';
  (document.head || document.documentElement).appendChild(style);

  const normalize = (value) => (value || '').toString()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/\s+/g, ' ')
    .trim()
    .toLowerCase();

  const hide = (element) => {
    if (!element || element === document.body ||
        element === document.documentElement) return;
    element.setAttribute(hiddenAttr, '1');
  };

  const hidePrintReceipt = () => {
    const controls = Array.from(document.querySelectorAll(
      'button, a, input[type="button"], input[type="submit"], [role="button"], .btn, [class*="button"]'
    ));
    controls.forEach((element) => {
      const label = normalize(
        (element.innerText || element.textContent || '') + ' ' +
        (element.getAttribute('aria-label') || '') + ' ' +
        (element.getAttribute('title') || '') + ' ' +
        (element.value || '')
      );
      if (label.includes('imprimir comprovante')) hide(element);
    });
  };

  const hideAccountDropdown = () => {
    const menus = Array.from(document.querySelectorAll(
      '[role="menu"], .dropdown-menu, .mat-menu-panel, .MuiMenu-paper, ' +
      '.ant-dropdown, .popover, [class*="dropdown"], [class*="user-menu"], ' +
      '[class*="profile-menu"]'
    ));
    menus.forEach((menu) => {
      const text = normalize(menu.innerText || menu.textContent || '');
      if (text.includes('sair') && text.includes('magri')) hide(menu);
    });
  };

  const hideTopNavigation = () => {
    const semanticSelector =
      'header, nav, [role="banner"], .navbar, .topbar, .app-header, ' +
      '.main-header, [class*="navbar"], [class*="topbar"], ' +
      '[class*="app-header"], [class*="main-header"]';

    const semantic = Array.from(document.body.querySelectorAll(semanticSelector));
    const broad = Array.from(document.body.querySelectorAll('div, section'));
    const candidates = Array.from(new Set(semantic.concat(broad)))
      .map((element) => ({ element, rect: element.getBoundingClientRect() }))
      .filter(({ element, rect }) =>
        element.getAttribute(hiddenAttr) !== '1' &&
        rect.width >= window.innerWidth * 0.78 &&
        rect.top <= 8 &&
        rect.bottom >= 45 &&
        rect.bottom <= 185 &&
        rect.height >= 45 &&
        rect.height <= 185
      );

    if (!candidates.length) return;
    const semanticCandidates = candidates.filter(({ element }) =>
      element.matches(semanticSelector)
    );
    const pool = semanticCandidates.length ? semanticCandidates : candidates;
    pool.sort((a, b) =>
      (b.rect.width * b.rect.height) - (a.rect.width * a.rect.height)
    );
    hide(pool[0].element);
  };

  const clean = () => {
    const path = window.location.pathname.toLowerCase();
    if ((path.endsWith('/login') || path.endsWith('/login/')) &&
        document.querySelector('input[type="password"]')) return;
    hideTopNavigation();
    hideAccountDropdown();
    hidePrintReceipt();
  };

  clean();
  const observer = new MutationObserver(() => clean());
  observer.observe(document.documentElement, {
    childList: true,
    subtree: true
  });
  window.addEventListener('resize', clean, { passive: true });
  window.addEventListener('orientationchange', () => {
    window.setTimeout(clean, 250);
  }, { passive: true });
})();
