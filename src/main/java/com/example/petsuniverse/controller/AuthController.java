package com.example.petsuniverse.controller;

import com.example.petsuniverse.entity.TipoDocumento;
import com.example.petsuniverse.entity.TipoUsuario;
import com.example.petsuniverse.entity.Usuario;
import com.example.petsuniverse.repository.UsuarioRepository;
import com.example.petsuniverse.service.TipoDocumentoService;
import com.example.petsuniverse.service.TipoUsuarioService;
import com.example.petsuniverse.service.UsuarioService;
import com.example.petsuniverse.service.RecuperacionClaveService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;
import com.example.petsuniverse.validation.MayorEdad;

@Controller
public class AuthController {
    private final UsuarioService usuarios;
    private final TipoDocumentoService tiposDocumento;
    private final TipoUsuarioService tiposUsuario;
    private final UsuarioRepository usuarioRepository;
    private final RecuperacionClaveService recuperacion;

    public AuthController(UsuarioService usuarios, TipoDocumentoService tiposDocumento,
                          TipoUsuarioService tiposUsuario, UsuarioRepository usuarioRepository,
                          RecuperacionClaveService recuperacion) {
        this.usuarios = usuarios;
        this.tiposDocumento = tiposDocumento;
        this.tiposUsuario = tiposUsuario;
        this.usuarioRepository = usuarioRepository;
        this.recuperacion = recuperacion;
    }

    @GetMapping("/login")
    public String login(HttpServletRequest request) {
        if (request.getSession(false) != null && request.getSession(false).getAttribute("usuarioId") != null) {
            boolean admin = Boolean.TRUE.equals(request.getSession(false).getAttribute("esAdministrador"));
            boolean veterinario = Boolean.TRUE.equals(request.getSession(false).getAttribute("esVeterinario"));
            return admin ? "redirect:/admin" : (veterinario ? "redirect:/panel-veterinario/agenda" : "redirect:/cuenta");
        }
        return "auth/login";
    }

    @PostMapping("/login")
    public String ingresar(@Valid @ModelAttribute LoginForm form, BindingResult result,
                           HttpServletRequest request, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", "Correo o contraseña incorrectos, o cuenta deshabilitada.");
            return "redirect:/login";
        }
        return usuarios.autenticar(form.email, form.clave).map(usuario -> {
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute("usuarioId", usuario.getIdUsuario());
            session.setAttribute("usuarioNombre", usuario.getNombre());
            session.setAttribute("usuarioApellido", usuario.getApellido());
            session.setAttribute("usuarioEmail", usuario.getEmail());
            session.setAttribute("fechaInicioSesion", java.time.LocalDateTime.now());
            boolean admin = esAdmin(usuario.getTipoUsuario());
            boolean veterinario = esVeterinario(usuario.getTipoUsuario());
            session.setAttribute("esAdministrador", admin);
            session.setAttribute("esVeterinario", veterinario);
            return admin ? "redirect:/admin" : (veterinario ? "redirect:/panel-veterinario/agenda" : "redirect:/cuenta");
        }).orElseGet(() -> {
            redirect.addFlashAttribute("error", "Correo o contraseña incorrectos, o cuenta deshabilitada.");
            return "redirect:/login";
        });
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("form", new RegistroForm());
        model.addAttribute("tiposDocumento", tiposDocumento.listar());
        model.addAttribute("fechaMaximaAdulto", LocalDate.now().minusYears(18));
        return "auth/registro";
    }

    @GetMapping("/recuperar-clave")
    public String recuperarClave() {
        return "auth/recuperar-clave";
    }

    @PostMapping("/recuperar-clave")
    public String solicitarRecuperacion(@ModelAttribute RecuperacionForm form, RedirectAttributes redirect) {
        String email = form.email == null ? "" : form.email.trim();
        if (email.isBlank() || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            redirect.addFlashAttribute("error", "Ingresa un correo electrónico válido.");
            return "redirect:/recuperar-clave";
        }
        try {
            recuperacion.solicitar(email);
            redirect.addFlashAttribute("mensaje", "Si el correo corresponde a una cuenta activa, enviaremos un enlace para crear una contraseña nueva. Revisa también la carpeta de correo no deseado.");
        } catch (org.springframework.mail.MailException ex) {
            redirect.addFlashAttribute("error", "No se pudo enviar el correo de recuperación. Verifica la configuración SMTP e inténtalo de nuevo.");
        } catch (IllegalStateException ex) {
            redirect.addFlashAttribute("error", "La recuperación de contraseña no está configurada. Contacta al administrador.");
        }
        return "redirect:/recuperar-clave";
    }

    @GetMapping("/restablecer-clave")
    public String restablecerClave(@org.springframework.web.bind.annotation.RequestParam(required = false) String token,
                                   Model model) {
        if (recuperacion.esTokenValido(token)) {
            RestablecerForm form = new RestablecerForm();
            form.setToken(token);
            model.addAttribute("form", form);
            model.addAttribute("token", token);
        } else model.addAttribute("error", "El enlace venció, no es válido o ya fue utilizado. Solicita uno nuevo.");
        return "auth/restablecer-clave";
    }

    @PostMapping("/restablecer-clave")
    public String guardarClaveNueva(@Valid @ModelAttribute("form") RestablecerForm form, BindingResult result,
                                    Model model, RedirectAttributes redirect) {
        if (!com.example.petsuniverse.service.PoliticaClave.esValida(form.clave)) result.rejectValue("clave", "Pattern", com.example.petsuniverse.service.PoliticaClave.mensaje());
        if (form.clave != null && form.clave.length() > 72) result.rejectValue("clave", "Size", "La contraseña no puede superar 72 caracteres.");
        if (form.clave == null || !form.clave.equals(form.confirmarClave)) result.rejectValue("confirmarClave", "Match", "Las contraseñas no coinciden.");
        if (result.hasErrors()) {
            model.addAttribute("token", form.token);
            return "auth/restablecer-clave";
        }
        try {
            recuperacion.restablecer(form.token, form.clave);
            redirect.addFlashAttribute("mensaje", "Contraseña actualizada. Ya puedes iniciar sesión.");
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/restablecer-clave";
        }
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult result,
                            Model model, RedirectAttributes redirect) {
        model.addAttribute("fechaMaximaAdulto", LocalDate.now().minusYears(18));
        if (!com.example.petsuniverse.service.PoliticaClave.esValida(form.clave)) result.rejectValue("clave", "Pattern", com.example.petsuniverse.service.PoliticaClave.mensaje());
        if (form.clave == null || !form.clave.equals(form.confirmarClave)) result.rejectValue("confirmarClave", "Match", "Las contraseñas no coinciden.");
        if (form.numDocumento != null && !form.numDocumento.matches("[0-9A-Za-z-]{4,20}")) {
            result.rejectValue("numDocumento", "Pattern", "Usa entre 4 y 20 letras, números o guiones.");
        }
        if (form.email != null && !form.email.isBlank()
                && usuarioRepository.findByEmailIgnoreCase(form.email.trim()).isPresent()) {
            result.rejectValue("email", "Duplicate", "Este correo ya está registrado.");
        }
        if (result.hasErrors()) {
            model.addAttribute("tiposDocumento", tiposDocumento.listar());
            return "auth/registro";
        }
        TipoDocumento documento = tiposDocumento.buscarPorId(form.tipoDocumentoId).orElse(null);
        if (documento == null) {
            model.addAttribute("error", "Selecciona un tipo de documento válido.");
            model.addAttribute("tiposDocumento", tiposDocumento.listar());
            return "auth/registro";
        }
        TipoUsuario tipoUsuario = tiposUsuario.listar().stream()
                .filter(tipo -> !esAdmin(tipo))
                .filter(tipo -> tipo.getNombreTipo() != null &&
                        (tipo.getNombreTipo().toLowerCase().contains("cliente") || tipo.getNombreTipo().toLowerCase().contains("usuario")))
                .findFirst().orElse(null);
        if (tipoUsuario == null) {
            model.addAttribute("error", "El administrador debe crear un tipo de usuario Cliente para habilitar el registro.");
            model.addAttribute("tiposDocumento", tiposDocumento.listar());
            return "auth/registro";
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(form.nombre.trim());
        usuario.setApellido(form.apellido.trim());
        usuario.setFechaNacimiento(form.fechaNacimiento);
        usuario.setNumDocumento(form.numDocumento.trim());
        usuario.setNumTelefono(form.numTelefono.trim());
        usuario.setEmail(form.email.trim());
        usuario.setClave(form.clave);
        usuario.setFechaVencimientoClave(LocalDate.now().plusDays(90));
        usuario.setEstado(true);
        usuario.setAutorizacionDatos(form.autorizacionDatos);
        usuario.setTipoDocumento(documento);
        usuario.setTipoUsuario(tipoUsuario);
        usuarios.guardar(usuario);
        redirect.addFlashAttribute("mensaje", "Cuenta creada. Ya puedes iniciar sesión.");
        return "redirect:/login";
    }

    @PostMapping("/logout")
    public String salir(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return "redirect:/";
    }

    private boolean esAdmin(TipoUsuario tipo) {
        return tipo != null && tipo.getNombreTipo() != null &&
                tipo.getNombreTipo().toLowerCase(java.util.Locale.ROOT).contains("admin");
    }

    private boolean esVeterinario(TipoUsuario tipo) {
        return tipo != null && tipo.getNombreTipo() != null
                && tipo.getNombreTipo().toLowerCase(java.util.Locale.ROOT).contains("veterin");
    }

    @Getter @Setter
    public static class LoginForm {
        @NotBlank @Email private String email;
        @NotBlank private String clave;
    }

    @Getter @Setter
    public static class RegistroForm {
        @NotBlank @Size(max = 45) private String nombre;
        @NotBlank @Size(max = 45) private String apellido;
        @jakarta.validation.constraints.NotNull @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
        @MayorEdad
        private LocalDate fechaNacimiento;
        @NotBlank @jakarta.validation.constraints.Pattern(regexp = "[0-9A-Za-z-]{4,20}", message = "Usa entre 4 y 20 letras, números o guiones.") private String numDocumento;
        @NotBlank @jakarta.validation.constraints.Pattern(regexp = "[0-9]{10}", message = "El teléfono debe tener exactamente 10 dígitos.") private String numTelefono;
        @NotBlank @Email @Size(max = 45) private String email;
        @NotBlank @Size(min = 12, max = 72) private String clave;
        @NotBlank private String confirmarClave;
        @jakarta.validation.constraints.NotNull private Integer tipoDocumentoId;
        @jakarta.validation.constraints.AssertTrue(message = "Debes autorizar el tratamiento de datos para crear la cuenta.")
        private boolean autorizacionDatos;
    }

    @Getter @Setter
    public static class RecuperacionForm {
        private String email;
    }

    @Getter @Setter
    public static class RestablecerForm {
        @NotBlank private String token;
        @NotBlank @Size(min = 12, max = 72) private String clave;
        @NotBlank private String confirmarClave;
    }
}
