package com.example.petsuniverse.repository;

import com.example.petsuniverse.entity.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de {@link Notificacion}.
 */
public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {
    @org.springframework.data.jpa.repository.Query("select n from Notificacion n where n.cita.mascota.usuario.idUsuario = :idUsuario and n.cita.mascota.usuario.estado = true order by n.cita.fecha desc, n.cita.hora desc")
    java.util.List<Notificacion> findByUsuario(@org.springframework.data.repository.query.Param("idUsuario") Integer idUsuario,
                                               org.springframework.data.domain.Pageable pageable);
}
