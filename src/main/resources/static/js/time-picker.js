(() => {
  const instances = new WeakMap();
  const owners = new WeakMap();
  const pad = value => String(value).padStart(2, '0');

  // Keep each modal outside scrollable/stacked cards so Bootstrap's backdrop
  // cannot cover or clip the picker. The value input remains in the form.
  function movePickersToBody() {
    document.querySelectorAll('.pu-time-modal').forEach(modal => {
      const field = modal.closest('.pu-time-field');
      if (!field) return;
      owners.set(modal, field);
      if (modal.parentElement !== document.body) document.body.appendChild(modal);
    });
  }

  if (document.body) movePickersToBody();
  else document.addEventListener('DOMContentLoaded', movePickersToBody, { once: true });

  const wrap = (value, min, max) => {
    const size = max - min + 1;
    return ((value - min) % size + size) % size + min;
  };

  function parseTime(value) {
    const match = /^(\d{2}):(\d{2})$/.exec(value || '');
    if (!match) return { hour: 9, minute: 0, period: 'AM', startY: null };

    const hour24 = Number(match[1]);
    const minute = Number(match[2]);
    if (hour24 > 23 || minute > 59) {
      return { hour: 9, minute: 0, period: 'AM', startY: null };
    }
    return {
      hour: hour24 % 12 || 12,
      minute,
      period: hour24 >= 12 ? 'PM' : 'AM',
      startY: null
    };
  }

  function fieldFor(modal) {
    return owners.get(modal) || modal?.closest('.pu-time-field');
  }

  function instanceFor(modal) {
    if (!modal || !modal.matches('.pu-time-modal')) return null;
    let instance = instances.get(modal);
    if (instance) return instance;

    const field = fieldFor(modal);
    const valueInput = field?.querySelector('[data-time-value]');
    const display = field?.querySelector('[data-time-display]');
    if (!field || !valueInput) return null;

    instance = { field, valueInput, display, draft: parseTime(valueInput.value) };
    instances.set(modal, instance);
    return instance;
  }

  function render(modal, instance) {
    modal.querySelectorAll('[data-time-part]').forEach(column => {
      const part = column.dataset.timePart;
      const current = instance.draft[part];
      const min = part === 'hour' ? 1 : 0;
      const max = part === 'hour' ? 12 : 59;
      column.querySelector('[data-time-neighbor="previous"]').textContent = pad(wrap(current - 1, min, max));
      column.querySelector('[data-time-current]').textContent = pad(current);
      column.querySelector('[data-time-neighbor="next"]').textContent = pad(wrap(current + 1, min, max));

      const wheel = column.querySelector('.pu-time-wheel');
      wheel.setAttribute('aria-valuenow', String(current));
      wheel.setAttribute('aria-valuemin', String(min));
      wheel.setAttribute('aria-valuemax', String(max));
      wheel.setAttribute('aria-valuetext', `${current} ${part === 'hour' ? 'horas' : 'minutos'}`);
    });

    modal.querySelectorAll('[data-time-period]').forEach(button => {
      button.setAttribute('aria-pressed', String(button.dataset.timePeriod === instance.draft.period));
    });
  }

  function adjust(modal, part, amount) {
    const instance = instanceFor(modal);
    if (!instance) return;
    if (part === 'hour') instance.draft.hour = wrap(instance.draft.hour + amount, 1, 12);
    else instance.draft.minute = wrap(instance.draft.minute + amount, 0, 59);
    render(modal, instance);
  }

  // Event delegation keeps the picker working if a form/modal is injected after page load.
  document.addEventListener('show.bs.modal', event => {
    const modal = event.target;
    if (!modal.matches?.('.pu-time-modal')) return;
    const instance = instanceFor(modal);
    if (!instance) return;
    instance.draft = parseTime(instance.valueInput.value);
    render(modal, instance);
  }, true);

  document.addEventListener('click', event => {
    const target = event.target instanceof Element ? event.target : event.target.parentElement;
    const stepButton = target?.closest('[data-time-step]');
    const periodButton = target?.closest('[data-time-period]');
    const confirmButton = target?.closest('[data-time-confirm]');
    const control = stepButton || periodButton || confirmButton;
    const modal = control?.closest('.pu-time-modal');
    if (!modal) return;

    event.preventDefault();
    const instance = instanceFor(modal);
    if (!instance) return;

    if (stepButton) {
      const part = stepButton.closest('[data-time-part]')?.dataset.timePart;
      if (part === 'hour' || part === 'minute') {
        adjust(modal, part, Number(stepButton.dataset.timeStep));
      }
    } else if (periodButton) {
      instance.draft.period = periodButton.dataset.timePeriod;
      render(modal, instance);
    } else if (confirmButton) {
      let hour24 = instance.draft.hour % 12;
      if (instance.draft.period === 'PM') hour24 += 12;
      instance.valueInput.value = `${pad(hour24)}:${pad(instance.draft.minute)}`;
      if (instance.display) {
        instance.display.textContent = `${instance.draft.hour}:${pad(instance.draft.minute)} ${instance.draft.period === 'AM' ? 'a. m.' : 'p. m.'}`;
      }
      instance.valueInput.dispatchEvent(new Event('input', { bubbles: true }));
      instance.valueInput.dispatchEvent(new Event('change', { bubbles: true }));
    }
  });

  document.addEventListener('wheel', event => {
    const target = event.target instanceof Element ? event.target : event.target.parentElement;
    const wheel = target?.closest('.pu-time-wheel');
    if (!wheel) return;
    event.preventDefault();
    const part = wheel.closest('[data-time-part]')?.dataset.timePart;
    if (part === 'hour' || part === 'minute') {
      adjust(wheel.closest('.pu-time-modal'), part, event.deltaY > 0 ? 1 : -1);
    }
  }, { passive: false });

  document.addEventListener('keydown', event => {
    const target = event.target instanceof Element ? event.target : event.target.parentElement;
    const wheel = target?.closest('.pu-time-wheel');
    if (!wheel || (event.key !== 'ArrowDown' && event.key !== 'ArrowUp')) return;
    event.preventDefault();
    const part = wheel.closest('[data-time-part]')?.dataset.timePart;
    if (part === 'hour' || part === 'minute') {
      adjust(wheel.closest('.pu-time-modal'), part, event.key === 'ArrowDown' ? 1 : -1);
    }
  });

  document.addEventListener('pointerdown', event => {
    const target = event.target instanceof Element ? event.target : event.target.parentElement;
    const wheel = target?.closest('.pu-time-wheel');
    if (!wheel) return;
    const instance = instanceFor(wheel.closest('.pu-time-modal'));
    if (instance) instance.draft.startY = event.clientY;
  });

  document.addEventListener('pointerup', event => {
    const target = event.target instanceof Element ? event.target : event.target.parentElement;
    const wheel = target?.closest('.pu-time-wheel');
    if (!wheel) return;
    const modal = wheel.closest('.pu-time-modal');
    const instance = instanceFor(modal);
    if (!instance || instance.draft.startY === null) return;
    const delta = event.clientY - instance.draft.startY;
    instance.draft.startY = null;
    if (Math.abs(delta) > 12) {
      const part = wheel.closest('[data-time-part]')?.dataset.timePart;
      if (part === 'hour' || part === 'minute') adjust(modal, part, delta < 0 ? 1 : -1);
    }
  });

  document.addEventListener('pointercancel', event => {
    const target = event.target instanceof Element ? event.target : event.target.parentElement;
    const wheel = target?.closest('.pu-time-wheel');
    const instance = wheel && instanceFor(wheel.closest('.pu-time-modal'));
    if (instance) instance.draft.startY = null;
  });
})();
