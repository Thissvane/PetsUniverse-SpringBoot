package com.example.petsuniverse.repository;

import com.example.petsuniverse.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de {@link Usuario}.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    java.util.Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdUsuarioNot(String email, Integer idUsuario);
    boolean existsByNumDocumentoAndIdUsuarioNot(String documento, Integer idUsuario);
    long countByEstadoTrue();
    long countByFechaRegistroBetween(java.time.LocalDate inicio, java.time.LocalDate fin);
    long countByFechaRegistroLessThanEqual(java.time.LocalDate fecha);
    long countByFechaRegistroIsNull();
}
