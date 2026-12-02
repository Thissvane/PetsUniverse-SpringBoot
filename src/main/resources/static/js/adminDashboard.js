/* Gráficas del panel general. Dibujan en <canvas> únicamente los datos que el servidor
   consultó en la base de datos y dejó en window.puDashboard (sin librerías externas). */
(() => {
    const datos = window.puDashboard || {};
    const AZUL = '#3b82f6';
    const PALETA_SERVICIOS = ['#2f7bf5', '#1ec8c8', '#8b5cf6', '#f5a623'];
    const huellaPerro = new Image();
    huellaPerro.src = '/img/huella-perro.png';

    function preparar(canvas) {
        const caja = canvas.getBoundingClientRect();
        const dpr = window.devicePixelRatio || 1;
        canvas.width = Math.max(1, Math.round(caja.width * dpr));
        canvas.height = Math.max(1, Math.round(caja.height * dpr));
        const ctx = canvas.getContext('2d');
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        return { ctx, w: caja.width, h: caja.height };
    }

    function escala(maximo) {
        const paso = Math.max(1, Math.ceil(Math.max(4, maximo) / 4));
        return { paso, max: paso * 4 };
    }

    function ejes(ctx, w, h, etiquetas, maximo) {
        const izq = 34, der = 10, arriba = 12, abajo = 30;
        const alto = h - arriba - abajo, ancho = w - izq - der;
        const { paso, max } = escala(maximo);
        ctx.font = '12px Poppins, system-ui, sans-serif';
        ctx.textBaseline = 'middle';
        ctx.textAlign = 'right';
        for (let i = 0; i <= 4; i++) {
            const y = arriba + alto - (alto * i) / 4;
            ctx.strokeStyle = '#e1e8f8';
            ctx.lineWidth = 1;
            ctx.beginPath(); ctx.moveTo(izq, y); ctx.lineTo(w - der, y); ctx.stroke();
            ctx.fillStyle = '#4a5f9c';
            ctx.fillText(String(paso * i), izq - 8, y);
        }
        ctx.textAlign = 'center';
        ctx.textBaseline = 'top';
        const ranura = ancho / etiquetas.length;
        etiquetas.forEach((texto, i) => {
            ctx.fillStyle = '#4a5f9c';
            ctx.fillText(texto, izq + ranura * i + ranura / 2, h - abajo + 9);
        });
        return { izq, arriba, alto, ancho, ranura, max };
    }

    function barras(id, etiquetas, valores) {
        const canvas = document.getElementById(id);
        if (!canvas) return;
        const { ctx, w, h } = preparar(canvas);
        const e = ejes(ctx, w, h, etiquetas, Math.max(0, ...valores));
        const ancho = Math.min(46, e.ranura * 0.5);
        valores.forEach((valor, i) => {
            const x = e.izq + e.ranura * i + (e.ranura - ancho) / 2;
            const alto = Math.max(3, (valor / e.max) * e.alto);
            const y = e.arriba + e.alto - alto;
            const grad = ctx.createLinearGradient(0, y, 0, y + alto);
            grad.addColorStop(0, valor === 0 ? '#bcd0fb' : '#5b9bff');
            grad.addColorStop(1, valor === 0 ? '#bcd0fb' : '#2f6df0');
            ctx.fillStyle = grad;
            ctx.beginPath();
            ctx.roundRect(x, y, ancho, alto, [8, 8, 2, 2]);
            ctx.fill();
        });
    }

    function linea(id, etiquetas, valores) {
        const canvas = document.getElementById(id);
        if (!canvas) return;
        const { ctx, w, h } = preparar(canvas);
        const presentes = valores.filter((v) => v !== null && v !== undefined);
        const e = ejes(ctx, w, h, etiquetas, Math.max(0, ...presentes));
        const puntos = [];
        valores.forEach((v, i) => {
            if (v === null || v === undefined) return;
            puntos.push({ x: e.izq + e.ranura * i + e.ranura / 2, y: e.arriba + e.alto - (v / e.max) * e.alto });
        });
        if (!puntos.length) return;
        const base = e.arriba + e.alto;
        const grad = ctx.createLinearGradient(0, e.arriba, 0, base);
        grad.addColorStop(0, 'rgba(59,130,246,.38)');
        grad.addColorStop(1, 'rgba(59,130,246,0)');
        ctx.beginPath();
        ctx.moveTo(puntos[0].x, base);
        puntos.forEach((p) => ctx.lineTo(p.x, p.y));
        ctx.lineTo(puntos[puntos.length - 1].x, base);
        ctx.closePath();
        ctx.fillStyle = grad;
        ctx.fill();
        ctx.beginPath();
        puntos.forEach((p, i) => (i ? ctx.lineTo(p.x, p.y) : ctx.moveTo(p.x, p.y)));
        ctx.strokeStyle = AZUL;
        ctx.lineWidth = 3;
        ctx.lineJoin = 'round';
        ctx.stroke();
        puntos.forEach((p, i) => {
            const ultimo = i === puntos.length - 1;
            ctx.beginPath();
            ctx.arc(p.x, p.y, ultimo ? 6 : 4, 0, Math.PI * 2);
            ctx.fillStyle = ultimo ? AZUL : '#fff';
            ctx.fill();
            ctx.lineWidth = ultimo ? 3 : 2;
            ctx.strokeStyle = ultimo ? '#fff' : AZUL;
            ctx.stroke();
        });
    }

    function huella(ctx, cx, cy, tam, color) {
        if (!huellaPerro.complete || !huellaPerro.naturalWidth) return;
        const lado = Math.max(1, Math.round(tam * 2));
        const mascara = document.createElement('canvas');
        mascara.width = lado;
        mascara.height = lado;
        const mascaraCtx = mascara.getContext('2d');
        mascaraCtx.drawImage(huellaPerro, 0, 0, lado, lado);
        mascaraCtx.globalCompositeOperation = 'source-in';
        mascaraCtx.fillStyle = color;
        mascaraCtx.fillRect(0, 0, lado, lado);
        ctx.drawImage(mascara, cx - lado / 2, cy - lado / 2);
    }

    function dona(id, valores, colores) {
        const canvas = document.getElementById(id);
        if (!canvas) return;
        const { ctx, w, h } = preparar(canvas);
        const total = valores.reduce((a, b) => a + b, 0);
        const cx = w / 2, cy = h / 2;
        const radio = Math.min(w, h) / 2 - 4;
        const grosor = radio * 0.44;
        const r = radio - grosor / 2;
        ctx.lineWidth = grosor;
        ctx.lineCap = 'butt';
        if (!total) {
            ctx.strokeStyle = '#e1e8f8';
            ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.stroke();
        } else {
            let angulo = -Math.PI / 2;
            valores.forEach((valor, i) => {
                if (!valor) return;
                const barrido = (valor / total) * Math.PI * 2;
                const hueco = valores.filter(Boolean).length > 1 ? 0.025 : 0;
                ctx.strokeStyle = colores[i % colores.length];
                ctx.beginPath();
                ctx.arc(cx, cy, r, angulo + hueco, angulo + barrido - hueco);
                ctx.stroke();
                angulo += barrido;
            });
        }
        ctx.beginPath();
        ctx.arc(cx, cy, radio - grosor - 2, 0, Math.PI * 2);
        ctx.fillStyle = '#fff';
        ctx.fill();
        huella(ctx, cx, cy + 2, (radio - grosor) * 0.5, '#7fd3e6');
    }

    function leyenda(id, etiquetas, porcentajes, colores, vacio) {
        const lista = document.getElementById(id);
        if (!lista) return;
        lista.textContent = '';
        if (!etiquetas.length) {
            const p = document.createElement('li');
            p.className = 'pu-legend-empty';
            p.textContent = vacio;
            lista.appendChild(p);
            return;
        }
        etiquetas.forEach((texto, i) => {
            const li = document.createElement('li');
            const punto = document.createElement('i');
            punto.style.backgroundColor = colores[i % colores.length];
            const nombre = document.createElement('span');
            nombre.textContent = texto;
            const valor = document.createElement('b');
            valor.textContent = `${porcentajes[i]}%`;
            li.append(punto, nombre, valor);
            lista.appendChild(li);
        });
    }

    function colorEstado(nombre) {
        const n = (nombre || '').toLowerCase();
        if (n.includes('confirm')) return '#17c3a5';
        if (n.includes('pend')) return '#2f7bf5';
        if (n.includes('cancel')) return '#b7bde8';
        if (n.includes('complet') || n.includes('atend')) return '#8b5cf6';
        return '#f5a623';
    }

    function dibujar() {
        barras('graficaSemana', datos.diasSemana || [], datos.citasPorDia || []);
        linea('graficaUsuarios', datos.diasSemana || [], datos.usuariosAcumulados || []);
        dona('graficaServicios', datos.serviciosValores || [], PALETA_SERVICIOS);
        const coloresEstado = (datos.estadosEtiquetas || []).map(colorEstado);
        dona('graficaEstados', datos.estadosValores || [], coloresEstado);
    }

    huellaPerro.addEventListener('load', dibujar);

    document.addEventListener('DOMContentLoaded', () => {
        leyenda('leyendaServicios', datos.serviciosEtiquetas || [], datos.serviciosPorcentajes || [],
            PALETA_SERVICIOS, 'Aún no hay citas en este periodo.');
        leyenda('leyendaEstados', datos.estadosEtiquetas || [], datos.estadosPorcentajes || [],
            (datos.estadosEtiquetas || []).map(colorEstado), 'Aún no hay citas registradas.');
        dibujar();
        let temporizador;
        window.addEventListener('resize', () => { clearTimeout(temporizador); temporizador = setTimeout(dibujar, 120); });
    });
})();
