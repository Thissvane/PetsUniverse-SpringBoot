document.addEventListener('DOMContentLoaded', () => {
  const menu = document.getElementById('puAccountMenu');
  const backdrop = document.querySelector('.pu-account-menu-backdrop');
  const toggle = document.querySelector('[data-account-menu-open]');
  if (!menu || !backdrop || !toggle) return;
  const closeButtons = menu.querySelectorAll('[data-account-menu-close]');
  const open = () => {
    menu.classList.add('is-open'); backdrop.classList.add('is-visible');
    menu.setAttribute('aria-hidden', 'false'); toggle.setAttribute('aria-expanded', 'true');
    document.body.classList.add('pu-menu-open'); menu.querySelector('a')?.focus();
  };
  const close = () => {
    menu.classList.remove('is-open'); backdrop.classList.remove('is-visible');
    menu.setAttribute('aria-hidden', 'true'); toggle.setAttribute('aria-expanded', 'false');
    document.body.classList.remove('pu-menu-open'); toggle.focus();
  };
  toggle.addEventListener('click', open);
  backdrop.addEventListener('click', close);
  closeButtons.forEach(button => button.addEventListener('click', close));
  document.addEventListener('keydown', event => { if (event.key === 'Escape' && menu.classList.contains('is-open')) close(); });
});
