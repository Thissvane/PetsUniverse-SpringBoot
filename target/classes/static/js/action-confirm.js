(() => {
  const modalNode = document.getElementById('modalConfirmarAccion');
  if (!modalNode || !window.bootstrap) return;
  const modal = bootstrap.Modal.getOrCreateInstance(modalNode);
  const message = document.getElementById('confirmActionMessage');
  const title = document.getElementById('confirmActionTitle');
  const accept = document.getElementById('confirmarAccion');
  const bypass = new WeakSet();
  let pending = null;

  function show({ element, form, submitter, text, heading, button, hint }) {
    pending = { element, form, submitter };
    message.textContent = text || '¿Estás seguro de que deseas continuar?';
    title.querySelector('span').textContent = heading || 'Confirmar acción';
    accept.textContent = button || 'Continuar';
    document.getElementById('confirmActionHint').textContent = hint || 'Esta acción requiere tu confirmación.';
    modal.show();
  }

  document.addEventListener('submit', event => {
    const form = event.target;
    if (!(form instanceof HTMLFormElement) || !form.hasAttribute('data-confirm-delete')) return;
    if (bypass.has(form)) { bypass.delete(form); return; }
    event.preventDefault();
    show({
      form,
      submitter: event.submitter,
      text: form.dataset.confirmDelete,
      heading: form.dataset.confirmTitle || 'Eliminar registro',
      button: form.dataset.confirmButton || 'Eliminar',
      hint: form.dataset.confirmHint || 'La acción no se puede deshacer.'
    });
  }, true);

  document.addEventListener('click', event => {
    const el = event.target instanceof Element ? event.target.closest('[data-confirm-admin]') : null;
    if (!el || el.hasAttribute('data-confirm-delete')) return;
    event.preventDefault();
    show({ element: el, text: el.dataset.confirmAdmin, heading: 'Confirmar acción', button: 'Continuar' });
  }, true);

  accept.addEventListener('click', () => {
    if (!pending) return;
    const action = pending;
    pending = null;
    modal.hide();
    if (action.form) {
      bypass.add(action.form);
      if (action.form.requestSubmit) action.form.requestSubmit(action.submitter || undefined);
      else action.form.submit();
    } else if (action.element) {
      const form = action.element.closest('form');
      if (form) form.requestSubmit();
      else if (action.element.href) window.location.assign(action.element.href);
      else action.element.click();
    }
  });

  modalNode.addEventListener('hidden.bs.modal', () => { pending = null; });
})();
