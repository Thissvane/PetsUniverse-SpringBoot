(() => {
  let formToSubmit = null;
  const modalElement = document.getElementById('modalConfirmarLogout');
  if (!modalElement || !window.bootstrap) return;

  const modal = bootstrap.Modal.getOrCreateInstance(modalElement);
  document.addEventListener('click', (event) => {
    const trigger = event.target.closest('[data-logout-confirm]');
    if (!trigger) return;
    event.preventDefault();
    formToSubmit = trigger.closest('form');
    modal.show();
  });

  document.getElementById('confirmarLogout')?.addEventListener('click', () => {
    if (formToSubmit) formToSubmit.requestSubmit();
  });

  modalElement.addEventListener('hidden.bs.modal', () => {
    formToSubmit = null;
  });
})();
