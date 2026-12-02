/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/JavaScript.js to edit this template
 */

/* ================================================
        PETS UNIVERSE - PANEL DE ADMINISTRADOR
   ================================================ */

document.addEventListener('DOMContentLoaded', function () {
    const sidebar = document.getElementById('adminSidebar');
    const toggleBtn = document.getElementById('adminSidebarToggle');
    const overlay = document.getElementById('adminOverlay');

    function cerrarSidebar() {
        sidebar.classList.remove('show');
        overlay.classList.remove('show');
        sidebar.setAttribute('aria-hidden', 'true');
        overlay.setAttribute('aria-hidden', 'true');
        toggleBtn.setAttribute('aria-expanded', 'false');
        toggleBtn.setAttribute('aria-label', 'Abrir menú de administración');
    }

    if (toggleBtn && sidebar && overlay) {
        function cerrarEnCambioDeViewport() { cerrarSidebar(); }
        window.addEventListener('resize', cerrarEnCambioDeViewport);
        toggleBtn.addEventListener('click', function () {
            const abierto = !sidebar.classList.contains('show');
            sidebar.classList.toggle('show', abierto);
            overlay.classList.toggle('show', abierto);
            sidebar.setAttribute('aria-hidden', String(!abierto));
            overlay.setAttribute('aria-hidden', String(!abierto));
            toggleBtn.setAttribute('aria-expanded', String(abierto));
            toggleBtn.setAttribute('aria-label', abierto ? 'Cerrar menú de administración' : 'Abrir menú de administración');
        });
        overlay.addEventListener('click', cerrarSidebar);
        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape' && sidebar.classList.contains('show')) cerrarSidebar();
        });
        sidebar.querySelectorAll('a').forEach(function (link) {
            link.addEventListener('click', cerrarSidebar);
        });
    }

    // Los formularios de alta se cargan como diálogo sobre la lista actual.
    let modalActivo = null;
    let focoAnterior = null;
    document.addEventListener('click', async function (event) {
        const link = event.target.closest('a[href]');
        if (!link || event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
        const destino = new URL(link.href, window.location.href);
        if (!/\/nuevo\/?$/.test(destino.pathname) || !link.closest('.admin-main')) return;
        event.preventDefault();
        if (modalActivo) return;
        focoAnterior = link;
        link.setAttribute('aria-busy', 'true');
        try {
            const response = await fetch(destino.href, { credentials: 'same-origin', headers: { 'X-Requested-With': 'XMLHttpRequest' } });
            if (!response.ok || response.redirected) throw new Error('No se pudo abrir el formulario.');
            const documentForm = new DOMParser().parseFromString(await response.text(), 'text/html');
            const page = documentForm.querySelector('main.admin-main');
            const form = page && page.querySelector('form');
            if (!form) throw new Error('El formulario no está disponible.');

            const overlayModal = document.createElement('div');
            overlayModal.className = 'pu-create-modal';
            overlayModal.setAttribute('role', 'presentation');
            const dialog = document.createElement('section');
            dialog.className = 'pu-create-dialog';
            dialog.setAttribute('role', 'dialog');
            dialog.setAttribute('aria-modal', 'true');
            const sourceHeading = page.querySelector('h1');
            const title = sourceHeading ? sourceHeading.textContent.trim() : 'Nuevo registro';
            const dialogId = `pu-create-title-${Date.now()}`;
            dialog.setAttribute('aria-labelledby', dialogId);

            const heading = document.createElement('header');
            heading.className = 'pu-create-modal-header';
            const headingIcon = document.createElement('span');
            headingIcon.className = 'pu-create-modal-icon';
            headingIcon.innerHTML = '<i class="bi bi-stars" aria-hidden="true"></i>';
            const headingCopy = document.createElement('div');
            const headingTitle = document.createElement('h2');
            headingTitle.id = dialogId;
            headingTitle.textContent = title;
            const sourceDescription = page.querySelector('header p');
            const headingDescription = document.createElement('p');
            headingDescription.textContent = sourceDescription ? sourceDescription.textContent.trim() : 'Completa la información para crear el registro.';
            headingCopy.append(headingTitle, headingDescription);
            const closeButton = document.createElement('button');
            closeButton.type = 'button';
            closeButton.className = 'pu-create-modal-close';
            closeButton.setAttribute('aria-label', 'Cerrar formulario');
            closeButton.innerHTML = '<i class="bi bi-x-lg" aria-hidden="true"></i>';
            heading.append(headingIcon, headingCopy, closeButton);

            const content = document.createElement('div');
            content.className = 'pu-create-modal-content';
            page.querySelectorAll(':scope > .alert').forEach(alert => content.appendChild(alert.cloneNode(true)));
            const formCopy = form.cloneNode(true);
            formCopy.classList.add('pu-create-modal-form');
            content.appendChild(formCopy);
            dialog.append(heading, content);
            overlayModal.appendChild(dialog);

            const styleAssets = [];
            documentForm.querySelectorAll('style').forEach(sourceStyle => {
                const style = document.createElement('style');
                style.textContent = sourceStyle.textContent;
                document.head.appendChild(style);
                styleAssets.push(style);
            });
            document.body.appendChild(overlayModal);
            document.body.classList.add('pu-modal-open');
            modalActivo = overlayModal;

            documentForm.querySelectorAll('script:not([src])').forEach(sourceScript => {
                const script = document.createElement('script');
                script.textContent = sourceScript.textContent;
                document.body.appendChild(script);
                styleAssets.push(script);
            });
            const cerrar = function () {
                if (!modalActivo) return;
                modalActivo.remove();
                styleAssets.forEach(asset => asset.remove());
                document.body.classList.remove('pu-modal-open');
                modalActivo = null;
                focoAnterior?.removeAttribute('aria-busy');
                focoAnterior?.focus();
            };
            closeButton.addEventListener('click', cerrar);
            content.querySelectorAll('a[href]').forEach(cancelLink => {
                if (/cancelar|volver/i.test(cancelLink.textContent)) {
                    cancelLink.addEventListener('click', event => { event.preventDefault(); cerrar(); });
                }
            });
            overlayModal.addEventListener('click', event => { if (event.target === overlayModal) cerrar(); });
            dialog.addEventListener('keydown', event => {
                if (event.key === 'Escape') { cerrar(); return; }
                if (event.key !== 'Tab') return;
                const controls = [...dialog.querySelectorAll('a[href],button:not([disabled]),input:not([disabled]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])')]
                    .filter(control => control.offsetParent !== null);
                if (!controls.length) return;
                if (event.shiftKey && document.activeElement === controls[0]) { event.preventDefault(); controls.at(-1).focus(); }
                else if (!event.shiftKey && document.activeElement === controls.at(-1)) { event.preventDefault(); controls[0].focus(); }
            });
            requestAnimationFrame(() => dialog.querySelector('input:not([type="hidden"]),select,textarea,button')?.focus());
        } catch (error) {
            window.location.assign(destino.href);
        } finally {
            link.removeAttribute('aria-busy');
        }
    });

    document.addEventListener('change', function (event) {
        if (event.target.id !== 'firmaPdf') return;
        const file = event.target.files && event.target.files[0];
        const label = document.getElementById('firmaPdfNombre');
        if (!label) return;
        if (!file) { label.textContent = 'PDF de máximo 5 MB.'; return; }
        if ((!file.type.toLowerCase().includes('pdf') && !file.name.toLowerCase().endsWith('.pdf')) || file.size > 5 * 1024 * 1024) {
            event.target.value = '';
            label.textContent = 'Selecciona un PDF válido de máximo 5 MB.';
            label.classList.add('text-danger');
            return;
        }
        label.classList.remove('text-danger');
        label.textContent = file.name;
    });

    // Búsqueda local reutilizable para las tablas de los módulos administrativos.
    document.querySelectorAll('[data-admin-list-search]').forEach(function (toolbar) {
        const input = toolbar.querySelector('[data-admin-list-query]');
        const count = toolbar.querySelector('[data-admin-list-count]');
        const filtersHost = toolbar.querySelector('[data-admin-list-filters]');
        let shell = toolbar.nextElementSibling;
        while (shell && !shell.matches('.table-responsive')) shell = shell.nextElementSibling;
        const table = shell && shell.querySelector('table');
        const body = table && table.tBodies[0];
        if (!input || !table || !body) return;

        const rows = Array.from(body.rows);
        const emptyRow = rows.find(row => row.querySelector('td[colspan]')) || null;
        const dataRows = rows.filter(row => row !== emptyRow);
        const normalize = value => (value || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('es');
        const headers = Array.from(table.querySelectorAll('thead th')).map(th => normalize(th.textContent));
        const filterColumns = [];
        const columnKinds = [
            { kind: 'Estado', test: label => /(^|\s)estado(\s|$)/.test(label) },
            { kind: 'Estado', test: label => /activo/.test(label) },
            { kind: 'Tipo', test: label => /tipo/.test(label) },
            { kind: 'Especie', test: label => /especie/.test(label) },
            { kind: 'Raza', test: label => /raza/.test(label) },
            { kind: 'Servicio', test: label => /servicio/.test(label) },
            { kind: 'Veterinario', test: label => /veterinario/.test(label) },
            { kind: 'Día', test: label => /dia de la semana/.test(label) },
            { kind: 'Propietario', test: label => /propietario/.test(label) },
            { kind: 'Mascota', test: label => /mascota/.test(label) }
        ];
        if (filtersHost) {
            headers.forEach((label, index) => {
                if (label.includes('accion') || label === 'id') return;
                const definition = columnKinds.find(candidate => candidate.test(label));
                if (!definition || filterColumns.some(item => item.index === index)) return;
                const values = new Map();
                dataRows.forEach(row => {
                    const label = (row.cells[index]?.textContent || '').trim();
                    const value = normalize(label);
                    if (value && !values.has(value)) values.set(value, label);
                });
                if (!values.size) return;
                const select = document.createElement('select');
                select.className = 'pu-list-filter-select';
                select.setAttribute('aria-label', `Filtrar por ${definition.kind.toLowerCase()}`);
                const all = document.createElement('option');
                all.value = '';
                all.textContent = `${definition.kind}: todos`;
                select.appendChild(all);
                [...values.entries()].sort((a, b) => a[1].localeCompare(b[1], 'es')).forEach(([value, label]) => {
                    const option = document.createElement('option');
                    option.value = value;
                    option.textContent = label;
                    select.appendChild(option);
                });
                filtersHost.appendChild(select);
                filterColumns.push({ index, select });
            });
        }
        const noMatch = document.createElement('tr');
        const noMatchCell = document.createElement('td');
        noMatchCell.colSpan = Math.max(1, table.querySelectorAll('thead th').length);
        noMatchCell.className = 'text-center text-muted py-3';
        noMatchCell.textContent = 'No se encontraron coincidencias.';
        noMatch.style.display = 'none';
        noMatch.appendChild(noMatchCell);
        body.appendChild(noMatch);

        const update = function () {
            const query = normalize(input.value.trim());
            let visible = 0;
            dataRows.forEach(row => {
                const matchesQuery = !query || normalize(row.textContent).includes(query);
                const matchesFilters = filterColumns.every(filter => !filter.select.value
                    || normalize(row.cells[filter.index]?.textContent).trim() === filter.select.value);
                const match = matchesQuery && matchesFilters;
                row.style.display = match ? '' : 'none';
                if (match) visible++;
            });
            if (emptyRow) emptyRow.style.display = dataRows.length > 0 ? 'none' : '';
            const filtered = query || filterColumns.some(filter => filter.select.value);
            noMatch.style.display = !dataRows.length || !filtered || visible > 0 ? 'none' : '';
            if (count) count.textContent = filtered
                ? `${visible} de ${dataRows.length} ${dataRows.length === 1 ? 'registro' : 'registros'}`
                : `${dataRows.length} ${dataRows.length === 1 ? 'registro' : 'registros'}`;
        };
        input.addEventListener('input', update);
        filterColumns.forEach(filter => filter.select.addEventListener('change', update));
        update();
    });

    const modalServicio = document.getElementById('modalServicio');
    const formServicio = document.getElementById('formServicio');
    if (modalServicio && formServicio) {
        const titulo = modalServicio.querySelector('.modal-title');
        const accion = formServicio.elements.accion;
        const idServicio = formServicio.elements.idServicio;
        modalServicio.addEventListener('show.bs.modal', function (event) {
            const trigger = event.relatedTarget;
            formServicio.reset();
            if (trigger && trigger.hasAttribute('data-servicio-edit')) {
                accion.value = 'actualizar';
                idServicio.value = trigger.dataset.id;
                formServicio.elements.descripcion.value = trigger.dataset.descripcion || '';
                formServicio.elements.tipoServicio.value = trigger.dataset.tipo || '';
                formServicio.elements.duracion.value = trigger.dataset.duracion || '';
                formServicio.elements.precio.value = trigger.dataset.precio || '';
                formServicio.elements.estado.value = trigger.dataset.estado || 'false';
                if (titulo) titulo.textContent = 'Editar servicio';
            } else {
                accion.value = 'crear';
                idServicio.value = '';
                if (titulo) titulo.textContent = 'Registrar servicio';
            }
        });
    }
});
