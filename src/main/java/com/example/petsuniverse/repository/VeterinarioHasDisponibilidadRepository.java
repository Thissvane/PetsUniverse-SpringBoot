package com.example.petsuniverse.repository;

import com.example.petsuniverse.entity.VeterinarioHasDisponibilidad;
import com.example.petsuniverse.entity.VeterinarioHasDisponibilidadId;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de {@link VeterinarioHasDisponibilidad}.
 */
public interface VeterinarioHasDisponibilidadRepository extends JpaRepository<VeterinarioHasDisponibilidad, VeterinarioHasDisponibilidadId> {
    @org.springframework.data.jpa.repository.Query("select vh from VeterinarioHasDisponibilidad vh where vh.disponibilidad.idDisponibilidad = :disponibilidadId")
    java.util.List<VeterinarioHasDisponibilidad> findByDisponibilidadId(@org.springframework.data.repository.query.Param("disponibilidadId") Integer disponibilidadId);
    @org.springframework.data.jpa.repository.Query("select vh from VeterinarioHasDisponibilidad vh "
            + "join fetch vh.disponibilidad d join fetch vh.veterinario v "
            + "where v.usuario.idUsuario = :usuarioId and v.usuario.estado = true "
            + "order by d.diaSemana, d.horaInicio")
    java.util.List<VeterinarioHasDisponibilidad> findHorarioActivoPorUsuario(
            @org.springframework.data.repository.query.Param("usuarioId") Integer usuarioId);
}
