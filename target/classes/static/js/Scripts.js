document.addEventListener('DOMContentLoaded', () => {
    initializeLoginForm();
    initializeRegistrationForm();
    initializePasswordToggles();
    initializeAppointmentWizard();
});

function initializeLoginForm() {
    const form = document.getElementById('loginForm');
    const submitButton = form?.querySelector('.btn-access');
    if (!form || !submitButton) return;

    form.addEventListener('submit', () => {
        if (!form.checkValidity()) return;
        submitButton.classList.add('loading');
        submitButton.disabled = true;
        submitButton.setAttribute('aria-busy', 'true');
    });
}

function initializeRegistrationForm() {
    const form = document.getElementById('registroForm');
    const phoneInput = document.querySelector('[name="numTelefono"], [name="numero_telefono"]');

    if (phoneInput) {
        phoneInput.addEventListener('input', () => {
            phoneInput.value = phoneInput.value.replace(/\D/g, '');
        });
        phoneInput.addEventListener('blur', () => {
            setFieldValidation(
                phoneInput,
                phoneInput.value.length === 0 || phoneInput.value.length === 10,
                'El número de teléfono debe tener exactamente 10 dígitos.'
            );
        });
    }

    if (!form) return;

    form.addEventListener('submit', (event) => {
        const password = form.elements.clave;
        const confirmation = form.elements.confirmarClave || form.elements.clave_confirmar;
        const isSecurePassword = /^(?=.*\p{Lu})(?=.*\p{Ll})(?=.*\p{Nd})(?=.*[^\p{L}\p{N}\s])[^\s]{12,72}$/u.test(password.value);

        if (!isSecurePassword) {
            event.preventDefault();
            setFieldValidation(
                password,
                false,
                'Usa entre 12 y 72 caracteres, con mayúscula, minúscula, número y carácter especial.'
            );
            password.focus();
            return;
        }

        setFieldValidation(password, true, '');
        if (password.value === confirmation.value) return;

        event.preventDefault();
        window.alert('Las contraseñas no coinciden. Verifica los datos e inténtalo de nuevo.');
        confirmation.focus();
    });
}

function setFieldValidation(input, isValid, message) {
    input.classList.toggle('is-invalid', !isValid);
    const container = input.closest('.input-icon-wrapper') || input;
    let feedback = container.nextElementSibling;

    if (!feedback?.classList.contains('invalid-feedback')) {
        feedback = document.createElement('div');
        feedback.className = 'invalid-feedback';
        container.insertAdjacentElement('afterend', feedback);
    }
    feedback.textContent = isValid ? '' : message;
}

function initializePasswordToggles() {
    document.querySelectorAll('[data-toggle-password]').forEach((control) => {
        control.addEventListener('click', () => togglePasswordVisibility(control));
        control.addEventListener('keydown', (event) => {
            if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault();
                togglePasswordVisibility(control);
            }
        });
    });
}

function togglePasswordVisibility(control) {
    const input = document.getElementById(control.dataset.togglePassword);
    if (!input) return;

    const showPassword = input.type === 'password';
    input.type = showPassword ? 'text' : 'password';
    control.classList.toggle('is-visible', showPassword);
    control.setAttribute('aria-label', showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña');
    control.setAttribute('aria-pressed', String(showPassword));

    if (control.classList.contains('bi')) {
        control.classList.toggle('bi-eye', showPassword);
        control.classList.toggle('bi-eye-slash', !showPassword);
    }
}

function initializeAppointmentWizard() {
    const nextButton = document.getElementById('btnNextStep');
    const previousButton = document.getElementById('btnPrevStep');
    if (!nextButton || !previousButton) return;

    let currentStep = 1;
    const totalSteps = 4;
    configureSelectableCards('.pet-selectable-card', '.check-icon');
    const selectedPetInput = document.getElementById('mascotaSeleccionada');
    const appointmentForm = document.getElementById('formAgendamientoDinamico');
    const selectedServiceInput = document.getElementById('servicioSeleccionado');
    const firstPet = document.querySelector('.pet-selectable-card.selected') || document.querySelector('.pet-selectable-card');
    if (firstPet && selectedPetInput) selectedPetInput.value = firstPet.dataset.petId;
    document.querySelectorAll('.pet-selectable-card').forEach((card) => card.addEventListener('click', () => {
        if (selectedPetInput) selectedPetInput.value = card.dataset.petId;
    }));
    configureSelectableCards('.service-card');
    const serviceCards = [...document.querySelectorAll('.service-card')];
    const firstService = serviceCards.find((card) => card.classList.contains('selected')) || serviceCards[0];
    if (firstService && selectedServiceInput) selectedServiceInput.value = firstService.dataset.serviceId;
    serviceCards.forEach((card) => card.addEventListener('click', () => {
        if (selectedServiceInput) selectedServiceInput.value = card.dataset.serviceId;
    }));
    document.querySelectorAll('[data-service-launcher]').forEach((launcher) => {
        launcher.addEventListener('click', () => {
            const target = serviceCards.find((card) => card.dataset.serviceId === launcher.dataset.serviceId);
            if (!target) return;
            target.click();
        });
    });

    nextButton.addEventListener('click', () => {
        if (currentStep === 1 && !document.querySelector('.pet-selectable-card')) {
            window.location.assign(appointmentForm?.dataset.petsUrl || 'MascotasUsuarioServlet');
            return;
        }
        if (currentStep === totalSteps) {
            appointmentForm?.requestSubmit();
            return;
        }
        if (currentStep === 1 && !selectedPetInput?.value) {
            window.alert('Selecciona una mascota para continuar.');
            return;
        }
        if (currentStep === 2 && (!selectedServiceInput?.value || serviceCards.length === 0)) {
            window.alert('No hay servicios activos disponibles para agendar.');
            return;
        }
        if (currentStep === 3) {
            const veterinarian = document.getElementById('selectDoctor');
            const date = document.getElementById('inputFechaCita');
            const time = document.getElementById('inputHoraCita');
            if (!selectedServiceInput?.value || !veterinarian?.value || !date?.value || !time?.value) {
                window.alert('Selecciona un servicio, veterinario, fecha y hora para continuar.');
                veterinarian?.reportValidity();
                date?.reportValidity();
                time?.reportValidity();
                return;
            }
        }
        currentStep += 1;
        renderStep();
    });
    previousButton.addEventListener('click', () => {
        if (currentStep > 1) {
            currentStep -= 1;
            renderStep();
        }
    });

    function renderStep() {
        document.querySelectorAll('.wizard-step-pane').forEach((pane) => {
            const active = Number(pane.dataset.step) === currentStep;
            pane.classList.toggle('d-none', !active);
            pane.classList.toggle('active', active);
        });
        document.querySelectorAll('[data-step-indicator]').forEach((indicator) => {
            const active = Number(indicator.dataset.stepIndicator) === currentStep;
            indicator.classList.toggle('active', active);
            indicator.classList.toggle('fw-bold', active);
        });
        previousButton.style.display = currentStep === 1 ? 'none' : 'inline-block';
        nextButton.innerHTML = currentStep === totalSteps
            ? 'Confirmar Cita <i class="bi bi-check-circle ms-1"></i>'
            : 'Siguiente <i class="bi bi-arrow-right ms-1"></i>';
        if (currentStep === totalSteps) updateAppointmentSummary();
    }
}

function configureSelectableCards(selector, checkSelector) {
    const cards = document.querySelectorAll(selector);
    cards.forEach((card) => card.addEventListener('click', () => {
        cards.forEach((item) => {
            item.classList.remove('selected', 'border-primary');
            if (checkSelector) item.querySelector(checkSelector)?.classList.add('d-none');
        });
        card.classList.add('selected', 'border-primary');
        if (checkSelector) card.querySelector(checkSelector)?.classList.remove('d-none');
    }));
}

function updateAppointmentSummary() {
    const pet = document.querySelector('.pet-selectable-card.selected');
    const service = document.querySelector('.service-card.selected');
    const doctorSelect = document.getElementById('selectDoctor');
    const doctor = doctorSelect?.selectedOptions[0]?.textContent || 'No seleccionado';
    const date = document.getElementById('inputFechaCita')?.value || 'Por definir';
    const time = document.getElementById('inputHoraCita')?.value || 'Por definir';

    setText('sumPet', pet?.querySelector('.fw-bold')?.innerText || 'Sin seleccionar');
    setText('sumService', service?.dataset.service || 'Sin servicio seleccionado');
    setText('sumDoctor', doctor);
    setText('sumDateTime', `${date} a las ${time}`);
}

function setText(elementId, value) {
    const element = document.getElementById(elementId);
    if (element) element.innerText = value;
}
