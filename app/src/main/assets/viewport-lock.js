(function () {
  'use strict';

  const VIEWPORT_CONTENT =
    'width=device-width, initial-scale=1.0, minimum-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover';

  function lockViewportScale() {
    let head = document.head;
    if (!head) return;

    let viewport = document.querySelector('meta[name="viewport"]');
    if (!viewport) {
      viewport = document.createElement('meta');
      viewport.name = 'viewport';
      head.insertBefore(viewport, head.firstChild);
    }

    if (viewport.content !== VIEWPORT_CONTENT) {
      viewport.setAttribute('content', VIEWPORT_CONTENT);
    }

    const root = document.documentElement;
    if (root) {
      root.style.setProperty('-webkit-text-size-adjust', '100%', 'important');
      root.style.setProperty('text-size-adjust', '100%', 'important');
    }

    if (document.body) {
      document.body.style.setProperty('-webkit-text-size-adjust', '100%', 'important');
      document.body.style.setProperty('text-size-adjust', '100%', 'important');
    }
  }

  lockViewportScale();

  // Reapply after the responsive portal changes its own viewport metadata.
  const observer = new MutationObserver(function () {
    lockViewportScale();
  });

  if (document.documentElement) {
    observer.observe(document.documentElement, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ['content']
    });
  }

  window.addEventListener('orientationchange', function () {
    window.setTimeout(lockViewportScale, 100);
    window.setTimeout(lockViewportScale, 350);
  }, { passive: true });

  window.addEventListener('resize', function () {
    lockViewportScale();
  }, { passive: true });
})();
