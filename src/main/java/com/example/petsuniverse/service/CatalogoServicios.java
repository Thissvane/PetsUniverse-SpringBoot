package com.example.petsuniverse.service;

import com.example.petsuniverse.entity.Servicio;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CatalogoServicios {
    private static final String[][] ALIASES = {
        {"consulta general", "consulta general veterinaria"},
        {"consulta prioritaria", "consulta prioritaria veterinaria", "atencion prioritaria"},
        {"vacunacion", "vacunas"},
        {"peluqueria y spa", "peluqueria spa", "estetica y peluqueria", "peluqueria", "spa"},
        {"esterilizacion"}
    };
    private CatalogoServicios() { }

    public static String normalizar(String value) {
        return Normalizer.normalize(value == null ? "" : value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replace('&', 'y')
                .replaceAll("[^a-z0-9]+", " ").trim().replaceAll("\\s+", " ");
    }

    public static int indice(String description) {
        String value = normalizar(description);
        for (int i = 0; i < ALIASES.length; i++) for (String alias : ALIASES[i]) {
            String key = normalizar(alias);
            if (value.equals(key) || value.startsWith(key + " ")) return i;
        }
        return -1;
    }

    public static String nombre(int index) {
        return switch (index) {
            case 0 -> "Consulta General";
            case 1 -> "Consulta Prioritaria";
            case 2 -> "Vacunación";
            case 3 -> "Peluquería & Spa";
            case 4 -> "Esterilización";
            default -> "Servicio veterinario";
        };
    }

    public static String descripcion(int index) {
        return switch (index) {
            case 0 -> "Evaluación física completa para el diagnóstico preventivo o diagnóstico de síntomas.";
            case 1 -> "Atención médica rápida para casos no urgentes pero que requieren valoración el mismo día.";
            case 2 -> "Esquema completo de inmunización para cachorros y adultos.";
            case 3 -> "Corte de pelo según raza, baño relajante y limpieza de oídos y uñas.";
            case 4 -> "Procedimiento quirúrgico seguro realizado con anestesia monitoreada.";
            default -> "Atención veterinaria para tu mascota.";
        };
    }

    public static String imagen(int index) {
        return switch (index) {
            case 0 -> "consultaGeneral.jpg";
            case 1 -> "consultaPrioritaria.jpg";
            case 2 -> "vacunacion.jpg";
            case 3 -> "peluqueria.jpg";
            case 4 -> "esterilizacion.jpg";
            default -> "consultaGeneral.jpg";
        };
    }

    public static int categoria(int index) { return index < 2 ? 0 : index < 4 ? 1 : 2; }

    public static int categoria(Servicio service) {
        int indice = indice(service == null ? null : service.getDescripcion());
        if (indice >= 0) return categoria(indice);
        String tipo = normalizar(service == null || service.getTipoServicio() == null ? "" : service.getTipoServicio().getDescripcion());
        if (tipo.contains("cirugia") || tipo.contains("quirurg") || tipo.contains("especial")) return 2;
        if (tipo.contains("prevencion") || tipo.contains("estetica") || tipo.contains("preventiv")) return 1;
        if (tipo.contains("general") || tipo.contains("consulta") || tipo.contains("medicina")) return 0;
        return -1;
    }

    public static boolean visibleParaClientes(Servicio service) {
        String descripcion = normalizar(service == null ? null : service.getDescripcion());
        if (descripcion.startsWith("desparasitacion interna")) return false;
        return categoria(service) >= 0;
    }

    public static List<Servicio> cincoActivos(List<Servicio> all) {
        Servicio[] picks = new Servicio[ALIASES.length];
        if (all != null) for (Servicio service : all) {
            if (service == null || !Boolean.TRUE.equals(service.getEstado())) continue;
            int i = indice(service.getDescripcion());
            if (i < 0) continue;
            if (picks[i] == null || (indice(picks[i].getDescripcion()) == i
                    && !normalizar(picks[i].getDescripcion()).equals(normalizar(nombre(i)))
                    && normalizar(service.getDescripcion()).equals(normalizar(nombre(i))))) picks[i] = service;
        }
        List<Servicio> result = new ArrayList<>();
        for (Servicio service : picks) if (service != null) result.add(service);
        return result;
    }

    public static List<Servicio> unicosParaAdministrar(List<Servicio> all) {
        Servicio[] picks = new Servicio[ALIASES.length];
        List<Servicio> custom = new ArrayList<>();
        if (all != null) for (Servicio service : all) {
            if (service == null) continue;
            int i = indice(service.getDescripcion());
            if (i < 0) { custom.add(service); continue; }
            if (picks[i] == null || (!normalizar(picks[i].getDescripcion()).equals(normalizar(nombre(i)))
                    && normalizar(service.getDescripcion()).equals(normalizar(nombre(i))))) picks[i] = service;
        }
        List<Servicio> result = new ArrayList<>();
        for (Servicio service : picks) if (service != null) result.add(service);
        result.addAll(custom);
        return result;
    }
}
