/* Búsqueda y paginación del lado del cliente para las tablas del panel de administración.
   Los datos ya vienen completos desde la base de datos; este script solo los filtra y los pagina. */
(() => {
    const normalizar = (texto) => (texto || '').normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();

    document.addEventListener('DOMContentLoaded', () => {
        document.querySelectorAll('[data-pu-table]').forEach(iniciar);
    });

    function iniciar(tarjeta) {
        const tabla = tarjeta.querySelector('table');
        if (!tabla || !tabla.tBodies[0]) return;
        const filas = [...tabla.tBodies[0].rows].filter((fila) => !fila.hasAttribute('data-pu-empty'));
        const filaVacia = tabla.tBodies[0].querySelector('[data-pu-empty]');
        const info = tarjeta.querySelector('[data-pu-info]');
        const pager = tarjeta.querySelector('[data-pu-pager]');
        const sinResultados = tarjeta.querySelector('[data-pu-noresults]');
        const etiqueta = tarjeta.dataset.puLabel || 'registros';
        const porPagina = Number(tarjeta.dataset.pageSize) || 10;
        const buscador = document.querySelector('[data-pu-search]');
        const textos = filas.map((fila) => normalizar(fila.textContent));
        let visibles = filas.map((_, i) => i);
        let pagina = 1;

        function filtrar() {
            const consulta = normalizar(buscador ? buscador.value.trim() : '');
            visibles = filas.map((_, i) => i).filter((i) => !consulta || textos[i].includes(consulta));
            pagina = 1;
            pintar();
        }

        function pintar() {
            const total = visibles.length;
            const paginas = Math.max(1, Math.ceil(total / porPagina));
            pagina = Math.min(pagina, paginas);
            const desde = (pagina - 1) * porPagina;
            const hasta = Math.min(desde + porPagina, total);
            const mostrar = new Set(visibles.slice(desde, hasta));
            filas.forEach((fila, i) => { fila.hidden = !mostrar.has(i); });
            if (filaVacia) filaVacia.hidden = filas.length > 0;
            if (sinResultados) sinResultados.hidden = !(filas.length > 0 && total === 0);
            if (info) {
                info.textContent = total === 0
                    ? `Mostrando 0 de 0 ${etiqueta}`
                    : `Mostrando ${desde + 1} - ${hasta} de ${total} ${etiqueta}`;
            }
            if (pager) dibujarPager(paginas);
        }

        function dibujarPager(paginas) {
            pager.textContent = '';
            const boton = (contenido, destino, opciones = {}) => {
                const b = document.createElement('button');
                b.type = 'button';
                b.innerHTML = contenido;
                b.disabled = Boolean(opciones.deshabilitado);
                if (opciones.activo) b.classList.add('is-active');
                if (opciones.etiqueta) b.setAttribute('aria-label', opciones.etiqueta);
                b.addEventListener('click', () => { pagina = destino; pintar(); });
                pager.appendChild(b);
            };
            boton('<i class="bi bi-arrow-left"></i>', pagina - 1, { deshabilitado: pagina === 1, etiqueta: 'Página anterior' });
            const inicio = Math.max(1, Math.min(pagina - 2, paginas - 4));
            const fin = Math.min(paginas, inicio + 4);
            for (let n = inicio; n <= fin; n++) boton(String(n), n, { activo: n === pagina, etiqueta: `Página ${n}` });
            boton('<i class="bi bi-arrow-right"></i>', pagina + 1, { deshabilitado: pagina === paginas, etiqueta: 'Página siguiente' });
        }

        if (buscador) buscador.addEventListener('input', filtrar);
        pintar();
    }
})();