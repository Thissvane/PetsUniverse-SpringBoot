document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('registroForm');
    const birthDate = document.getElementById('fechaNacimiento');
    const birthDateError = document.getElementById('fechaNacimientoError');
    const consent = document.getElementById('autorizacionDatos');
    const consentError = document.getElementById('autorizacionError');
    const modal = document.getElementById('modalPoliticaDatos');
    const policyContent = document.getElementById('contenidoPoliticaDatos');
    const readCheckbox = document.getElementById('confirmarLecturaPolitica');
    const acceptButton = document.getElementById('aceptarPoliticaDatos');
    const password = document.getElementById('clave');
    const confirmation = document.getElementById('confirmarClave');
    const passwordPattern = /^(?=.*\p{Lu})(?=.*\p{Ll})(?=.*\p{Nd})(?=.*[^\p{L}\p{N}\s])[^\s]{12,72}$/u;

    const validatePassword = () => {
        if (!password) return true;
        const valid = passwordPattern.test(password.value);
        password.setCustomValidity(valid || !password.value
            ? ''
            : 'La contraseña debe tener entre 12 y 72 caracteres, mayúscula, minúscula, número y símbolo.');
        password.classList.toggle('is-invalid', !valid && Boolean(password.value));
        password.closest('.input-icon-wrapper')?.classList.toggle('has-field-error', !valid && Boolean(password.value));
        password.setAttribute('aria-invalid', String(!valid && Boolean(password.value)));
        return valid;
    };

    const validateConfirmation = () => {
        if (!password || !confirmation) return true;
        const valid = Boolean(confirmation.value) && password.value === confirmation.value;
        confirmation.setCustomValidity(valid || !confirmation.value ? '' : 'Las contraseñas no coinciden.');
        confirmation.classList.toggle('is-invalid', !valid && Boolean(confirmation.value));
        confirmation.closest('.input-icon-wrapper')?.classList.toggle('has-field-error', !valid && Boolean(confirmation.value));
        confirmation.setAttribute('aria-invalid', String(!valid && Boolean(confirmation.value)));
        const error = document.getElementById('confirmarClaveError');
        if (error && confirmation.value) error.textContent = valid ? '' : 'Las contraseñas no coinciden.';
        return valid;
    };

    password?.addEventListener('input', () => {
        validatePassword();
        if (confirmation?.value) validateConfirmation();
    });
    confirmation?.addEventListener('input', validateConfirmation);

    if (birthDate) {
        const today = new Date();
        const latestBirthDate = new Date(today.getFullYear() - 18, today.getMonth(), today.getDate());
        const localDate = [
            latestBirthDate.getFullYear(),
            String(latestBirthDate.getMonth() + 1).padStart(2, '0'),
            String(latestBirthDate.getDate()).padStart(2, '0')
        ].join('-');
        birthDate.max = localDate;

        const validateAge = () => {
            const valid = !birthDate.value || birthDate.value <= localDate;
            const message = 'Debes ser mayor de edad (18 años o más) para crear una cuenta.';
            birthDate.setCustomValidity(valid ? '' : message);
            birthDate.classList.toggle('is-invalid', !valid);
            if (birthDateError) {
                birthDateError.textContent = valid ? '' : message;
                birthDateError.style.display = valid ? 'none' : 'block';
            }
            return valid;
        };
        birthDate.addEventListener('input', validateAge);
        birthDate.addEventListener('change', validateAge);
    }

    const canAcceptPolicy = () => {
        if (!policyContent || !readCheckbox) return;
        const reachedEnd = policyContent.scrollTop + policyContent.clientHeight >= policyContent.scrollHeight - 4;
        if (reachedEnd) {
            readCheckbox.disabled = false;
            const message = document.getElementById('mensajeLecturaPolitica');
            if (message) message.innerHTML = '<i class="bi bi-check-circle-fill" aria-hidden="true"></i> Ya puedes confirmar que leíste la política.';
        }
    };

    if (modal && policyContent && readCheckbox && acceptButton && consent) {
        modal.addEventListener('shown.bs.modal', () => {
            canAcceptPolicy();
            policyContent.focus();
        });
        policyContent.addEventListener('scroll', canAcceptPolicy);
        readCheckbox.addEventListener('change', () => {
            acceptButton.disabled = !readCheckbox.checked;
        });
        acceptButton.addEventListener('click', () => {
            if (!readCheckbox.checked) return;
            consent.disabled = false;
            consent.checked = true;
            consent.dispatchEvent(new Event('change', { bubbles: true }));
            const help = document.getElementById('policyHelp');
            if (help) help.textContent = 'Política leída y aceptada.';
            bootstrap.Modal.getOrCreateInstance(modal).hide();
        });
    }

    document.querySelectorAll('[data-bs-toggle="popover"]').forEach((element) => {
        bootstrap.Popover.getOrCreateInstance(element);
    });

    if (form) {
        form.addEventListener('submit', (event) => {
            if (!validatePassword()) {
                event.preventDefault();
                password?.reportValidity();
                password?.focus();
                return;
            }
            if (!validateConfirmation()) {
                event.preventDefault();
                confirmation?.reportValidity();
                confirmation?.focus();
                return;
            }
            if (birthDate && !birthDate.checkValidity()) {
                event.preventDefault();
                birthDate.reportValidity();
                birthDate.focus();
                return;
            }
            if (consent && (consent.disabled || !consent.checked)) {
                event.preventDefault();
                if (consentError) {
                    consentError.textContent = 'Lee y acepta la política de tratamiento de datos para continuar.';
                    consentError.style.display = 'block';
                }
                document.getElementById('policyHelp')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
        });
        consent?.addEventListener('change', () => {
            if (consentError) consentError.textContent = '';
        });
    }
});
