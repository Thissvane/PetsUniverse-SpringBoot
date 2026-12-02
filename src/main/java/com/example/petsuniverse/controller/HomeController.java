package com.example.petsuniverse.controller;

import com.example.petsuniverse.entity.Servicio;
import com.example.petsuniverse.service.CatalogoServicios;
import com.example.petsuniverse.service.ServicioService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Página de inicio con el acceso a los módulos.
 */
@Controller
public class HomeController {

    private final ServicioService servicios;

    public HomeController(ServicioService servicios) {
        this.servicios = servicios;
    }

    @GetMapping("/")
    public String inicio(HttpServletRequest request, HttpServletResponse response, Model model) {
        var session = request.getSession(false);
        if (session != null && Boolean.TRUE.equals(session.getAttribute("esAdministrador"))) {
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            response.setHeader("Pragma", "no-cache");
            return "redirect:/admin";
        }
        List<String> categorias = List.of("Medicina General", "Prevención & Estética", "Cirugía & Especialidades");
        Map<Integer, List<Servicio>> porCategoria = new LinkedHashMap<>();
        for (int i = 0; i < categorias.size(); i++) porCategoria.put(i, new ArrayList<>());
        for (Servicio servicio : servicios.serviciosPublicos()) {
            int index = CatalogoServicios.indice(servicio.getDescripcion());
            if (index >= 0) porCategoria.get(CatalogoServicios.categoria(index)).add(servicio);
        }
        model.addAttribute("categorias", categorias);
        model.addAttribute("serviciosPorCategoria", porCategoria);
        return "index";
    }
}
