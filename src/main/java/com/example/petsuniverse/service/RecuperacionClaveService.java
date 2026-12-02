package com.example.petsuniverse.service;

import com.example.petsuniverse.entity.Usuario;
import com.example.petsuniverse.repository.UsuarioRepository;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecuperacionClaveService {
    private static final long DURACION_SEGUNDOS = 30 * 60;
    private final UsuarioRepository usuarios;
    private final UsuarioService usuarioService;
    private final JavaMailSender mailSender;
    private final String baseUrl;
    private final String secret;
    private final String from;

    public RecuperacionClaveService(UsuarioRepository usuarios, UsuarioService usuarioService,
            JavaMailSender mailSender,
            @Value("${app.recovery.base-url}") String baseUrl,
            @Value("${app.recovery.secret}") String secret,
            @Value("${SMTP_FROM:no-reply@petsuniverse.local}") String from) {
        this.usuarios = usuarios;
        this.usuarioService = usuarioService;
        this.mailSender = mailSender;
        this.baseUrl = baseUrl;
        this.secret = secret;
        this.from = from;
    }

    public void solicitar(String email) {
        verificarSecretoConfigurado();
        Optional<Usuario> encontrado = usuarios.findByEmailIgnoreCase(email.trim())
                .filter(user -> Boolean.TRUE.equals(user.getEstado()));
        if (encontrado.isEmpty()) return;

        Usuario user = encontrado.get();
        String token = crearToken(user);
        String url = baseUrl.replaceAll("/+$", "") + "/restablecer-clave?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("Restablecer contraseña | Pets Universe");
        message.setText("Hola " + user.getNombre() + ",\n\nPara crear una nueva contraseña, abre este enlace dentro de los próximos 30 minutos:\n"
                + url + "\n\nSi no solicitaste este cambio, ignora este correo.");
        mailSender.send(message);
    }

    public boolean esTokenValido(String token) {
        return buscarUsuario(token).isPresent();
    }

    @Transactional
    public void restablecer(String token, String nuevaClave) {
        Usuario user = buscarUsuario(token).orElseThrow(() -> new IllegalArgumentException(
                "El enlace venció o ya fue utilizado. Solicita uno nuevo."));
        if (!PoliticaClave.esValida(nuevaClave)) throw new IllegalArgumentException(PoliticaClave.mensaje());
        usuarioService.restablecerClave(user.getIdUsuario(), nuevaClave);
    }

    private String crearToken(Usuario user) {
        long expiresAt = Instant.now().getEpochSecond() + DURACION_SEGUNDOS;
        String payload = user.getIdUsuario() + ":" + expiresAt + ":" + huella(user.getClave());
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encodedPayload + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(firmar(encodedPayload));
    }

    private Optional<Usuario> buscarUsuario(String token) {
        try {
            String[] parts = token == null ? new String[0] : token.split("\\.", -1);
            if (parts.length != 2 || !MessageDigest.isEqual(firmar(parts[0]), Base64.getUrlDecoder().decode(parts[1]))) {
                return Optional.empty();
            }
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String[] values = payload.split(":", -1);
            if (values.length != 3 || Long.parseLong(values[1]) < Instant.now().getEpochSecond()) return Optional.empty();
            int id = Integer.parseInt(values[0]);
            return usuarios.findById(id).filter(user -> Boolean.TRUE.equals(user.getEstado())
                    && MessageDigest.isEqual(huella(user.getClave()).getBytes(StandardCharsets.UTF_8),
                            values[2].getBytes(StandardCharsets.UTF_8)));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    private byte[] firmar(String value) {
        try {
            verificarSecretoConfigurado();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo validar el enlace de recuperación.", ex);
        }
    }

    private void verificarSecretoConfigurado() {
        if (secret == null || secret.length() < 32 || secret.startsWith("change-this")) {
            throw new IllegalStateException("Configura RECOVERY_SECRET con al menos 32 caracteres aleatorios.");
        }
    }

    private String huella(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo preparar el enlace de recuperación.", ex);
        }
    }
}
