package com.example.petsuniverse.repository;

import com.example.petsuniverse.entity.Veterinario;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de {@link Veterinario}.
 */
public interface VeterinarioRepository extends JpaRepository<Veterinario, Integer> {
    java.util.List<Veterinario> findByUsuarioEstadoTrueOrderByUsuarioApellidoAsc();

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select v from Veterinario v where v.idVeterinario = :id")
    java.util.Optional<Veterinario> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Integer id);

    java.util.Optional<Veterinario> findFirstByUsuario_IdUsuarioAndUsuario_EstadoTrue(Integer usuarioId);
    boolean existsByNumLicenciaIgnoreCaseAndIdVeterinarioNot(String numLicencia, Integer idVeterinario);

    @org.springframework.data.jpa.repository.Query("select count(v) from Veterinario v where v.usuario.estado = true")
    long contarActivos();
}
