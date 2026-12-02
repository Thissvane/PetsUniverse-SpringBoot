package com.example.petsuniverse.repository;

import com.example.petsuniverse.entity.Mascota;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de {@link Mascota}.
 */
public interface MascotaRepository extends JpaRepository<Mascota, Integer> {
    @org.springframework.data.jpa.repository.Query("select m from Mascota m join fetch m.raza r join fetch r.especie where m.usuario.idUsuario = :idUsuario and m.usuario.estado = true order by m.nombre")
    java.util.List<Mascota> findActivasDeUsuario(@org.springframework.data.repository.query.Param("idUsuario") Integer idUsuario);
}
