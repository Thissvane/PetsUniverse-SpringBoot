package com.example.petsuniverse.service;

import com.example.petsuniverse.entity.Usuario;
import com.example.petsuniverse.repository.UsuarioRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Lógica de negocio de {@link Usuario}. Almacena la clave siempre cifrada con BCrypt.
 */
@Service
public class UsuarioService extends CrudService<Usuario, Integer> {

    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UsuarioService(UsuarioRepository repository) {
        super(repository);
        this.usuarioRepository = repository;
    }

    /**
     * Guarda el usuario. Si es una edición y la clave llega vacía, conserva la clave actual;
     * si llega en texto plano, la cifra antes de persistir.
     */
    @Override
    @Transactional
    public Usuario guardar(Usuario usuario) {
        if (usuario.getFechaNacimiento() == null
                || usuario.getFechaNacimiento().plusYears(18).isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("El usuario debe tener al menos 18 años.");
        }
        boolean claveVacia = usuario.getClave() == null || usuario.getClave().isBlank();
        boolean nuevo = usuario.getIdUsuario() == null;
        if (!nuevo) {
            Usuario actual = usuarioRepository.findById(usuario.getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
            if (claveVacia) usuario.setClave(actual.getClave());
            if (usuario.getFechaVencimientoClave() == null) usuario.setFechaVencimientoClave(actual.getFechaVencimientoClave());
            if (usuario.getFechaRegistro() == null) usuario.setFechaRegistro(actual.getFechaRegistro());
            if (usuario.getAutorizacionDatos() == null) usuario.setAutorizacionDatos(actual.getAutorizacionDatos());
        } else if (!claveVacia && !estaCifrada(usuario.getClave())) {
            usuario.setClave(encoder.encode(usuario.getClave()));
            if (usuario.getFechaVencimientoClave() == null) usuario.setFechaVencimientoClave(LocalDate.now().plusDays(90));
        }
        if (nuevo && usuario.getFechaRegistro() == null) usuario.setFechaRegistro(LocalDate.now());
        if (usuario.getEstado() == null) usuario.setEstado(Boolean.TRUE);
        if (usuario.getAutorizacionDatos() == null) usuario.setAutorizacionDatos(Boolean.FALSE);
        return super.guardar(usuario);
    }

    @Transactional
    public Optional<Usuario> autenticar(String email, String clave) {
        if (email == null || clave == null) return Optional.empty();
        return usuarioRepository.findByEmailIgnoreCase(email.trim()).filter(usuario -> {
            if (!Boolean.TRUE.equals(usuario.getEstado()) || !coincide(clave, usuario.getClave())) return false;
            if (!estaCifrada(usuario.getClave())) usuario.setClave(encoder.encode(clave));
            return true;
        });
    }

    @Transactional
    public void deshabilitar(Integer id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
        usuario.setEstado(false);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public boolean cambiarClave(Integer id, String claveActual, String claveNueva) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getEstado())
                || !coincide(claveActual, usuario.getClave()) || claveNueva == null
                || claveNueva.equals(claveActual)) return false;
        usuario.setClave(encoder.encode(claveNueva));
        usuario.setFechaVencimientoClave(LocalDate.now().plusDays(90));
        usuarioRepository.save(usuario);
        return true;
    }

    @Transactional
    public void restablecerClave(Integer id, String claveNueva) {
        if (!PoliticaClave.esValida(claveNueva)) {
            throw new IllegalArgumentException(PoliticaClave.mensaje());
        }
        Usuario usuario = usuarioRepository.findById(id)
                .filter(user -> Boolean.TRUE.equals(user.getEstado()))
                .orElseThrow(() -> new IllegalArgumentException("La cuenta no está disponible."));
        usuario.setClave(encoder.encode(claveNueva));
        usuario.setFechaVencimientoClave(LocalDate.now().plusDays(90));
        usuarioRepository.save(usuario);
    }

    private boolean coincide(String plain, String stored) {
        if (plain == null || stored == null) return false;
        if (estaCifrada(stored)) return encoder.matches(plain, stored);
        try {
            StringBuilder sha256 = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(plain.getBytes(StandardCharsets.UTF_8))) {
                sha256.append(String.format("%02x", b & 0xff));
            }
            return MessageDigest.isEqual(sha256.toString().getBytes(StandardCharsets.UTF_8), stored.getBytes(StandardCharsets.UTF_8))
                    || MessageDigest.isEqual(plain.getBytes(StandardCharsets.UTF_8), stored.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("No se pudo validar la clave.", ex);
        }
    }

    private boolean estaCifrada(String clave) {
        return clave.startsWith("$2a$") || clave.startsWith("$2b$") || clave.startsWith("$2y$");
    }
}
