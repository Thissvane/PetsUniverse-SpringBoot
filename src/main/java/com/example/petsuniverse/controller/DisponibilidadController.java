package com.example.petsuniverse.controller;

import com.example.petsuniverse.entity.Disponibilidad;
import com.example.petsuniverse.service.DisponibilidadService;
import com.example.petsuniverse.service.VeterinarioService;
import com.example.petsuniverse.service.VeterinarioHasDisponibilidadService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador de vistas (Thymeleaf) de {@link Disponibilidad}: {@code /disponibilidad}.
 */
@Controller
@RequestMapping("/disponibilidad")
public class DisponibilidadController {

    private static final String VISTA_LISTA = "Disponibilidad/Disponibilidad";
    private static final String VISTA_FORMULARIO = "Disponibilidad/NuevoDisponibilidad";
    private static final String REDIRECCION = "redirect:/disponibilidad";

    private final DisponibilidadService service;
    private final VeterinarioService veterinarioService;
    private final VeterinarioHasDisponibilidadService asignaciones;

    public DisponibilidadController(DisponibilidadService service, VeterinarioService veterinarioService,
            VeterinarioHasDisponibilidadService asignaciones) {
        this.service = service;
        this.veterinarioService = veterinarioService;
        this.asignaciones = asignaciones;
    }

    @GetMapping
    public String listar(Model model) {
        java.util.List<Disponibilidad> lista = service.listar();
        java.util.Map<Integer, String> asignados = new java.util.HashMap<>();
        for (Disponibilidad horario : lista) {
            asignaciones.buscarPorDisponibilidad(horario.getIdDisponibilidad()).stream().findFirst().ifPresent(a ->
                    asignados.put(horario.getIdDisponibilidad(), a.getVeterinario().getUsuario().getNombre() + " " + a.getVeterinario().getUsuario().getApellido()));
        }
        model.addAttribute("lista", lista);
        model.addAttribute("veterinarioPorDisponibilidad", asignados);
        return VISTA_LISTA;
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("objeto", new DisponibilidadForm());
        cargarListas(model);
        return VISTA_FORMULARIO;
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable("id") Integer id, Model model, RedirectAttributes redirect) {
        return service.buscarPorId(id).map(objeto -> {
            DisponibilidadForm form = new DisponibilidadForm();
            form.setIdDisponibilidad(objeto.getIdDisponibilidad());
            form.setDiasSemana(java.util.List.of(objeto.getDiaSemana()));
            form.setHoraInicio(objeto.getHoraInicio());
            form.setHoraFin(objeto.getHoraFin());
            asignaciones.buscarPorDisponibilidad(id).stream().findFirst()
                    .ifPresent(a -> form.setVeterinarioId(a.getId().getVeterinarioId()));
            model.addAttribute("objeto", form);
            cargarListas(model);
            return VISTA_FORMULARIO;
        }).orElseGet(() -> {
            redirect.addFlashAttribute("error", "El registro solicitado no existe.");
            return REDIRECCION;
        });
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("objeto") DisponibilidadForm objeto, BindingResult result,
                          Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            cargarListas(model);
            return VISTA_FORMULARIO;
        }
        try {
            service.guardarHorarios(objeto.getIdDisponibilidad(), objeto.getDiasSemana(), objeto.getVeterinarioId(),
                    objeto.getHoraInicio(), objeto.getHoraFin());
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            cargarListas(model);
            return VISTA_FORMULARIO;
        } catch (DataIntegrityViolationException ex) {
            model.addAttribute("error", "No fue posible guardar: hay un dato duplicado o inválido.");
            cargarListas(model);
            return VISTA_FORMULARIO;
        }
        redirect.addFlashAttribute("mensaje", "Registro guardado correctamente.");
        return REDIRECCION;
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable("id") Integer id, RedirectAttributes redirect) {
        try {
            service.eliminarHorario(id);
            redirect.addFlashAttribute("mensaje", "Registro eliminado correctamente.");
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "No se puede eliminar: el registro está relacionado con otros datos.");
        }
        return REDIRECCION;
    }

    private void cargarListas(Model model) {
        model.addAttribute("veterinarios", veterinarioService.listar().stream()
                .filter(v -> v.getUsuario() != null && Boolean.TRUE.equals(v.getUsuario().getEstado())).toList());
    }
}
