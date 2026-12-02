package com.example.petsuniverse.controller;

import com.example.petsuniverse.entity.Servicio;
import com.example.petsuniverse.service.ServicioService;
import com.example.petsuniverse.service.TipoServicioService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import org.springframework.dao.DataAccessException;

/**
 * Controlador de vistas (Thymeleaf) de {@link Servicio}: {@code /servicio}.
 */
@Controller
@RequestMapping("/servicio")
public class ServicioController {

    private static final String VISTA_LISTA = "Servicio/Servicio";
    private static final String VISTA_FORMULARIO = "Servicio/NuevoServicio";
    private static final String REDIRECCION = "redirect:/servicio";

    private final ServicioService service;
    private final TipoServicioService tipoServicioService;
    private final JdbcTemplate jdbc;

    public ServicioController(ServicioService service, TipoServicioService tipoServicioService, JdbcTemplate jdbc) {
        this.service = service;
        this.tipoServicioService = tipoServicioService;
        this.jdbc = jdbc;
    }

    @GetMapping
    public String listar(Model model) {
        var lista = service.serviciosAdministrables();
        lista.forEach(item -> item.setNombre(nombreServicio(item.getIdServicio(), item.getDescripcion())));
        model.addAttribute("lista", lista);
        return VISTA_LISTA;
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("objeto", new Servicio());
        model.addAttribute("tieneFoto", false);
        cargarListas(model);
        return VISTA_FORMULARIO;
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable("id") Integer id, Model model, RedirectAttributes redirect) {
        return service.buscarPorId(id).map(objeto -> {
            objeto.setNombre(nombreServicio(id, objeto.getDescripcion()));
            model.addAttribute("objeto", objeto);
            model.addAttribute("tieneFoto", tieneFoto(objeto.getIdServicio()));
            cargarListas(model);
            return VISTA_FORMULARIO;
        }).orElseGet(() -> {
            redirect.addFlashAttribute("error", "El registro solicitado no existe.");
            return REDIRECCION;
        });
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("objeto") Servicio objeto, BindingResult result,
                          @RequestParam(name = "imagen", required = false) MultipartFile imagen,
                          Model model, RedirectAttributes redirect) {
        if (objeto.getTipoServicio() == null || objeto.getTipoServicio().getIdTipoServicio() == null) {
            result.rejectValue("tipoServicio.idTipoServicio", "NotNull", "Seleccione una opción.");
        }
        if (result.hasErrors()) {
            cargarListas(model);
            return VISTA_FORMULARIO;
        }
        if (imagen != null && !imagen.isEmpty() && imagen.getSize() > 4 * 1024 * 1024) {
            result.reject("imagen.tamano", "La imagen debe pesar máximo 4 MB.");
        }
        if (result.hasErrors()) {
            cargarListas(model);
            return VISTA_FORMULARIO;
        }
        try {
            objeto.setNombre(objeto.getNombre().trim());
            if (imagen != null && !imagen.isEmpty()) validarImagen(imagen);
        } catch (IOException | IllegalArgumentException ex) {
            result.reject("imagen.invalida", ex.getMessage() == null ? "Revisa el nombre y el archivo de imagen." : ex.getMessage());
            cargarListas(model);
            return VISTA_FORMULARIO;
        }
        try {
            objeto.setDescripcion(objeto.getDescripcion().trim());
            if (objeto.getEstado() == null) objeto.setEstado(false);
            service.guardar(objeto);
            jdbc.update("INSERT INTO servicio_extra (servicio_id_servicio, nombre) VALUES (?, ?) ON DUPLICATE KEY UPDATE nombre = VALUES(nombre)", objeto.getIdServicio(), objeto.getNombre());
            if (imagen != null && !imagen.isEmpty()) guardarImagen(objeto.getIdServicio(), imagen);
        } catch (DataIntegrityViolationException | IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage() == null ? "No fue posible guardar: revisa los datos." : ex.getMessage());
            cargarListas(model);
            return VISTA_FORMULARIO;
        } catch (IOException | DataAccessException ex) {
            model.addAttribute("error", "No se pudo guardar la imagen. Usa JPG o PNG de hasta 4 MB.");
            cargarListas(model);
            return VISTA_FORMULARIO;
        }
        redirect.addFlashAttribute("mensaje", "Registro guardado correctamente.");
        return REDIRECCION;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam(defaultValue = "false") boolean activo,
                                RedirectAttributes redirect) {
        service.buscarPorId(id).ifPresentOrElse(servicio -> {
            servicio.setEstado(activo);
            service.guardar(servicio);
        }, () -> redirect.addFlashAttribute("error", "El servicio ya no existe."));
        return REDIRECCION;
    }

    @GetMapping(value = "/publico/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Integer id) {
        try {
            return jdbc.query("SELECT contenido, tipo_contenido FROM servicio_extra WHERE servicio_id_servicio = ? AND contenido IS NOT NULL", rs -> {
                if (!rs.next()) return ResponseEntity.notFound().<byte[]>build();
                return ResponseEntity.ok().contentType(MediaType.parseMediaType(rs.getString("tipo_contenido")))
                        .cacheControl(CacheControl.noCache()).body(rs.getBytes("contenido"));
            }, id);
        } catch (DataAccessException | IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    private void guardarImagen(Integer id, MultipartFile archivo) throws IOException {
        validarImagen(archivo);
        byte[] bytes = archivo.getBytes();
        String tipo = switch (archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> "image/jpeg";
            case "image/png" -> "image/png";
            default -> throw new IllegalArgumentException("Usa una imagen JPG o PNG.");
        };
        jdbc.update("INSERT INTO servicio_extra (servicio_id_servicio, contenido, tipo_contenido) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE contenido = VALUES(contenido), tipo_contenido = VALUES(tipo_contenido)", id, bytes, tipo);
    }

    private void validarImagen(MultipartFile archivo) throws IOException {
        String tipo = archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase(Locale.ROOT);
        if (!tipo.equals("image/jpeg") && !tipo.equals("image/png")) throw new IllegalArgumentException("Usa una imagen JPG o PNG de hasta 4 MB.");
        var imagen = ImageIO.read(new ByteArrayInputStream(archivo.getBytes()));
        if (imagen == null || imagen.getWidth() > 4000 || imagen.getHeight() > 4000) throw new IllegalArgumentException("La imagen debe ser JPG o PNG válida.");
    }

    public String nombreServicio(Integer id, String alternativa) {
        try { return jdbc.queryForObject("SELECT nombre FROM servicio_extra WHERE servicio_id_servicio = ?", String.class, id); }
        catch (DataAccessException ex) { return alternativa; }
    }

    public boolean tieneFoto(Integer id) {
        try { return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM servicio_extra WHERE servicio_id_servicio = ? AND contenido IS NOT NULL)", Boolean.class, id)); }
        catch (DataAccessException ex) { return false; }
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable("id") Integer id, RedirectAttributes redirect) {
        try {
            service.eliminar(id);
            redirect.addFlashAttribute("mensaje", "Registro eliminado correctamente.");
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "No se puede eliminar: el registro está relacionado con otros datos.");
        }
        return REDIRECCION;
    }

    private void cargarListas(Model model) {
        model.addAttribute("tiposServicio", tipoServicioService.listar());
    }
}
