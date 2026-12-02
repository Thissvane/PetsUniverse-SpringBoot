package com.example.petsuniverse.controller;

import com.example.petsuniverse.repository.CitaRepository;
import com.example.petsuniverse.repository.ServicioRepository;
import com.example.petsuniverse.repository.UsuarioRepository;
import com.example.petsuniverse.repository.VeterinarioRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Panel general del administrador. Todas las cifras y gráficas se consultan en la base de datos
 * en cada carga de la página; no hay valores fijos.
 */
@Controller
public class AdminDashboardController {
    private static final List<String> DIAS = List.of("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom");

    private final UsuarioRepository usuarios;
    private final VeterinarioRepository veterinarios;
    private final CitaRepository citas;
    private final ServicioRepository servicios;

    public AdminDashboardController(UsuarioRepository usuarios, VeterinarioRepository veterinarios,
                                    CitaRepository citas, ServicioRepository servicios) {
        this.usuarios = usuarios;
        this.veterinarios = veterinarios;
        this.citas = citas;
        this.servicios = servicios;
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        LocalDate hoy = LocalDate.now();
        LocalDate inicioSemana = hoy.with(DayOfWeek.MONDAY);
        LocalDate finSemana = inicioSemana.plusDays(6);

        // Tarjetas superiores
        model.addAttribute("totalUsuarios", usuarios.countByEstadoTrue());
        model.addAttribute("totalVeterinarios", veterinarios.contarActivos());
        model.addAttribute("citasHoy", citas.contarParaFecha(hoy));
        model.addAttribute("citasSemana", citas.contarEntreFechas(inicioSemana, finSemana));

        // Citas por día de la semana actual
        long[] citasPorDia = new long[7];
        for (var cita : citas.findByFechaBetweenOrderByFechaAscHoraAsc(inicioSemana, finSemana)) {
            citasPorDia[cita.getFecha().getDayOfWeek().getValue() - 1]++;
        }
        model.addAttribute("diasSemana", DIAS);
        model.addAttribute("citasPorDia", citasPorDia);
        model.addAttribute("hayCitasSemana", Arrays.stream(citasPorDia).anyMatch(v -> v > 0));

        // Categorías de servicio más solicitadas: citas de los últimos y próximos 90 días; top 3 y "Otros".
        List<String> serviciosEtiquetas = new ArrayList<>();
        List<Long> serviciosValores = new ArrayList<>();
        long otros = 0;
        for (Object[] fila : citas.contarPorCategoriaEntreFechas(hoy.minusDays(90), hoy.plusDays(90))) {
            long cantidad = ((Number) fila[1]).longValue();
            if (serviciosEtiquetas.size() < 3) {
                serviciosEtiquetas.add(String.valueOf(fila[0]));
                serviciosValores.add(cantidad);
            } else {
                otros += cantidad;
            }
        }
        if (otros > 0) {
            serviciosEtiquetas.add("Otros");
            serviciosValores.add(otros);
        }
        model.addAttribute("serviciosEtiquetas", serviciosEtiquetas);
        model.addAttribute("serviciosValores", serviciosValores);
        model.addAttribute("serviciosPorcentajes", porcentajes(serviciosValores));

        // Distribución de citas por estado (todas las citas registradas)
        List<String> estadosEtiquetas = new ArrayList<>();
        List<Long> estadosValores = new ArrayList<>();
        for (Object[] fila : citas.contarPorEstado()) {
            estadosEtiquetas.add(String.valueOf(fila[0]));
            estadosValores.add(((Number) fila[1]).longValue());
        }
        model.addAttribute("estadosEtiquetas", estadosEtiquetas);
        model.addAttribute("estadosValores", estadosValores);
        model.addAttribute("estadosPorcentajes", porcentajes(estadosValores));

        // Crecimiento de usuarios: total de cuentas registradas al cierre de cada día de la semana
        long sinFecha = usuarios.countByFechaRegistroIsNull();
        List<Long> acumulados = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate dia = inicioSemana.plusDays(i);
            acumulados.add(dia.isAfter(hoy) ? null : usuarios.countByFechaRegistroLessThanEqual(dia) + sinFecha);
        }
        model.addAttribute("usuariosAcumulados", acumulados);

        model.addAttribute("ultimasCitas", citas.findTop5ByOrderByFechaDescHoraDesc());
        return "admin/dashboard";
    }

    /** Porcentajes enteros que siempre suman 100 (método del mayor resto). */
    private static List<Integer> porcentajes(List<Long> valores) {
        int n = valores.size();
        long total = valores.stream().mapToLong(Long::longValue).sum();
        List<Integer> resultado = new ArrayList<>();
        if (total == 0) {
            valores.forEach(v -> resultado.add(0));
            return resultado;
        }
        int[] base = new int[n];
        double[] resto = new double[n];
        int suma = 0;
        for (int i = 0; i < n; i++) {
            double exacto = valores.get(i) * 100.0 / total;
            base[i] = (int) Math.floor(exacto);
            resto[i] = exacto - base[i];
            suma += base[i];
        }
        Integer[] orden = IntStream.range(0, n).boxed().sorted((a, b) -> Double.compare(resto[b], resto[a]))
                .toArray(Integer[]::new);
        for (int k = 0; k < 100 - suma; k++) base[orden[k]]++;
        for (int valor : base) resultado.add(valor);
        return resultado;
    }
}
