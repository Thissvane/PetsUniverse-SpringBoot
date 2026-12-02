package com.example.petsuniverse.config;

import com.example.petsuniverse.entity.Usuario;
import com.example.petsuniverse.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class SessionAuthInterceptor implements HandlerInterceptor {
    private final UsuarioRepository usuarios;

    public SessionAuthInterceptor(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (esPublico(path)) return true;

        HttpSession session = request.getSession(false);
        Integer userId = session == null ? null : (Integer) session.getAttribute("usuarioId");
        Usuario user = userId == null ? null : usuarios.findById(userId).orElse(null);
        if (user == null || !Boolean.TRUE.equals(user.getEstado())) {
            // Solo se invalida la sesión si había un usuario que ya no es válido. Una visita
            // anónima (p. ej. a /registro) tiene en sesión el token CSRF y no debe borrarse.
            if (session != null && userId != null) session.invalidate();
            if (path.startsWith("/api/")) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            } else {
                response.sendRedirect(request.getContextPath() + "/login?next=" +
                        java.net.URLEncoder.encode(path, java.nio.charset.StandardCharsets.UTF_8));
            }
            return false;
        }

        boolean admin = user.getTipoUsuario() != null && user.getTipoUsuario().getNombreTipo() != null
                && user.getTipoUsuario().getNombreTipo().toLowerCase(java.util.Locale.ROOT).contains("admin");
        boolean veterinario = user.getTipoUsuario() != null && user.getTipoUsuario().getNombreTipo() != null
                && user.getTipoUsuario().getNombreTipo().toLowerCase(java.util.Locale.ROOT).contains("veterin");
        request.setAttribute("currentUser", user);
        request.setAttribute("isAdmin", admin);
        request.setAttribute("isVeterinario", veterinario);
        if (veterinario && !path.equals("/panel-veterinario")
                && !path.startsWith("/panel-veterinario/") && !path.equals("/logout")) {
            response.sendRedirect(request.getContextPath() + "/panel-veterinario/agenda");
            return false;
        }
        if (!veterinario && path.startsWith("/panel-veterinario")) {
            response.sendRedirect(request.getContextPath() + (admin ? "/admin" : "/cuenta"));
            return false;
        }
        if ((path.startsWith("/api/") || esRutaAdministrativa(path)) && !admin
                && !(veterinario && path.startsWith("/panel-veterinario"))
                && !path.startsWith("/servicio/publico/")) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    private boolean esPublico(String path) {
        return path.equals("/") || path.equals("/login") || path.equals("/registro")
                || path.equals("/recuperar-clave") || path.equals("/restablecer-clave")
                || path.equals("/logout") || path.equals("/error") || path.equals("/favicon.ico")
                || path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/img/")
                || path.startsWith("/images/") || path.startsWith("/webjars/")
                || path.startsWith("/servicio/publico/");
    }

    private boolean esRutaAdministrativa(String path) {
        return !(path.equals("/cuenta") || path.startsWith("/cuenta/")
                || path.equals("/cita/agendar") || path.equals("/cita/mis-citas")
                || path.equals("/servicio/publico") || path.startsWith("/servicio/publico/"));
    }
}
