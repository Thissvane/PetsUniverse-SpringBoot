package com.example.petsuniverse.config;

import com.example.petsuniverse.entity.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Datos de navegación comunes a las vistas autenticadas. */
@ControllerAdvice(annotations = Controller.class)
public class LayoutModelAdvice {
    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(HttpServletRequest request) {
        return (Usuario) request.getAttribute("currentUser");
    }

    /** Fecha del día para el encabezado del panel de administración. */
    @ModelAttribute("fechaAdmin")
    public String fechaAdmin() {
        return java.time.LocalDate.now().format(java.time.format.DateTimeFormatter
                .ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", new java.util.Locale("es", "CO")));
    }

    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}