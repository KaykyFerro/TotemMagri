(function () {
  if (window.__magriAutoLoginInstalled) return;
  window.__magriAutoLoginInstalled = true;
  const username = __MAGRI_USERNAME__;
  const password = __MAGRI_PASSWORD__;
  let attempts = 0;
  let timer = null;
  let observer = null;

  const stopWatching = () => {
    if (timer) clearInterval(timer);
    if (observer) observer.disconnect();
  };
  const visible = (element) => {
    const style = window.getComputedStyle(element);
    return style.display !== 'none' &&
           style.visibility !== 'hidden' &&
           element.getClientRects().length > 0;
  };
  const setValue = (element, value) => {
    const setter = Object.getOwnPropertyDescriptor(
      window.HTMLInputElement.prototype, 'value'
    ).set;
    setter.call(element, value);
    element.dispatchEvent(new Event('input', { bubbles: true }));
    element.dispatchEvent(new Event('change', { bubbles: true }));
  };
  const fillAndSubmit = () => {
    if (window.__magriLoginSubmitted) return true;
    const fields = Array.from(document.querySelectorAll('input'))
      .filter((field) => visible(field) && !field.disabled && field.type !== 'hidden');
    const passwordField = fields.find((field) => field.type === 'password');
    if (!passwordField) return false;
    const usernameField =
      fields.find((field) => field.autocomplete === 'username') ||
      fields.find((field) =>
        /user|email|login|cpf|document/i.test(
          (field.name || '') + ' ' + (field.id || '') + ' ' +
          (field.placeholder || '') + ' ' + (field.autocomplete || '')
        ) && field.type !== 'password'
      ) ||
      fields.find((field) => field.type === 'email' ||
        (field.type === 'text' && field !== passwordField));
    if (!usernameField) return false;
    setValue(usernameField, username);
    setValue(passwordField, password);
    const form = passwordField.form || usernameField.form ||
      passwordField.closest('form') || usernameField.closest('form');
    const scope = form || document;
    const submitButton = Array.from(
      scope.querySelectorAll('button, input[type="submit"], [role="button"]')
    ).find((button) => {
      const label = ((button.innerText || '') + ' ' + (button.value || '') + ' ' +
        (button.getAttribute('aria-label') || '')).toLowerCase();
      return button.type === 'submit' || /entrar|acessar|login|continuar/.test(label);
    });
    window.__magriLoginSubmitted = true;
    if (submitButton) submitButton.click();
    else if (form && form.requestSubmit) form.requestSubmit();
    else if (form) form.submit();
    stopWatching();
    return true;
  };
  timer = setInterval(() => {
    attempts += 1;
    if (fillAndSubmit() || attempts >= 40) stopWatching();
  }, 500);
  observer = new MutationObserver(() => {
    if (fillAndSubmit()) stopWatching();
  });
  if (document.documentElement) {
    observer.observe(document.documentElement, { childList: true, subtree: true });
  }
  fillAndSubmit();
})();
