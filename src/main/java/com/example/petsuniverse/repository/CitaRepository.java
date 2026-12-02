package com.example.petsuniverse.repository;

import com.example.petsuniverse.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de {@link Cita}.
 */
public interface CitaRepository extends JpaRepository<Cita, Integer> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select c from Cita c where c.idCita = :citaId "
            + "and c.mascota.usuario.idUsuario = :usuarioId")
    java.util.Optional<Cita> findPropiaPorIdParaActualizar(
            @org.springframework.data.repository.query.Param("citaId") Integer citaId,
            @org.springframework.data.repository.query.Param("usuarioId") Integer usuarioId);

    @org.springframework.data.jpa.repository.Query("select case when count(c) > 0 then true else false end from Cita c "
            + "where c.veterinario.idVeterinario = :veterinarioId and c.fecha = :fecha and c.hora = :hora "
            + "and (c.estadoCita.nombreEstado is null or (lower(c.estadoCita.nombreEstado) not like '%cancel%' "
            + "and lower(c.estadoCita.nombreEstado) not like '%anul%' "
            + "and lower(c.estadoCita.nombreEstado) not like '%complet%'))")
    boolean existeCitaActivaEnHorario(@org.springframework.data.repository.query.Param("veterinarioId") Integer veterinarioId,
                                      @org.springframework.data.repository.query.Param("fecha") java.time.LocalDate fecha,
                                      @org.springframework.data.repository.query.Param("hora") java.time.LocalTime hora);

    @org.springframework.data.jpa.repository.Query("select case when count(c) > 0 then true else false end from Cita c "
            + "where c.veterinario.idVeterinario = :veterinarioId and c.fecha = :fecha and c.hora = :hora "
            + "and c.idCita <> :citaId and (c.estadoCita.nombreEstado is null or (lower(c.estadoCita.nombreEstado) not like '%cancel%' "
            + "and lower(c.estadoCita.nombreEstado) not like '%anul%' "
            + "and lower(c.estadoCita.nombreEstado) not like '%complet%'))")
    boolean existeOtraCitaActivaEnHorario(@org.springframework.data.repository.query.Param("veterinarioId") Integer veterinarioId,
                                          @org.springframework.data.repository.query.Param("fecha") java.time.LocalDate fecha,
                                          @org.springframework.data.repository.query.Param("hora") java.time.LocalTime hora,
                                          @org.springframework.data.repository.query.Param("citaId") Integer citaId);

    @org.springframework.data.jpa.repository.Query("select c from Cita c "
            + "join fetch c.mascota m join fetch m.usuario titular "
            + "join fetch m.raza r join fetch r.especie "
            + "join fetch c.servicio join fetch c.estadoCita "
            + "join fetch c.veterinario v join fetch v.usuario veterinarioUsuario "
            + "where veterinarioUsuario.idUsuario = :usuarioId and veterinarioUsuario.estado = true "
            + "and titular.estado = true and (c.fecha > :desde or (c.fecha = :desde and c.hora >= :horaActual)) "
            + "and c.fecha <= :hasta "
            + "and lower(c.estadoCita.nombreEstado) not like '%cancel%' "
            + "and lower(c.estadoCita.nombreEstado) not like '%complet%' "
            + "order by c.fecha asc, c.hora asc")
    java.util.List<Cita> findAgendaVeterinario(
            @org.springframework.data.repository.query.Param("usuarioId") Integer usuarioId,
            @org.springframework.data.repository.query.Param("desde") java.time.LocalDate desde,
            @org.springframework.data.repository.query.Param("horaActual") java.time.LocalTime horaActual,
            @org.springframework.data.repository.query.Param("hasta") java.time.LocalDate hasta,
            org.springframework.data.domain.Pageable limite);

    @org.springframework.data.jpa.repository.Query("select c from Cita c where c.mascota.usuario.idUsuario = :idUsuario and c.mascota.usuario.estado = true order by c.fecha desc, c.hora desc")
    java.util.List<Cita> findHistorialDeUsuario(@org.springframework.data.repository.query.Param("idUsuario") Integer idUsuario);

    @org.springframework.data.jpa.repository.Query("select count(c) from Cita c where c.fecha = :fecha")
    long contarParaFecha(@org.springframework.data.repository.query.Param("fecha") java.time.LocalDate fecha);

    @org.springframework.data.jpa.repository.Query("select count(c) from Cita c where c.fecha between :inicio and :fin")
    long contarEntreFechas(@org.springframework.data.repository.query.Param("inicio") java.time.LocalDate inicio,
                           @org.springframework.data.repository.query.Param("fin") java.time.LocalDate fin);

    java.util.List<Cita> findByFechaBetweenOrderByFechaAscHoraAsc(java.time.LocalDate inicio, java.time.LocalDate fin);

    java.util.List<Cita> findTop5ByOrderByFechaDescHoraDesc();

    @org.springframework.data.jpa.repository.Query("select e.nombreEstado, count(c) from Cita c "
            + "join c.estadoCita e group by e.idEstadoCita, e.nombreEstado order by count(c) desc")
    java.util.List<Object[]> contarPorEstado();

    @org.springframework.data.jpa.repository.Query("select s.descripcion, count(c) from Cita c "
            + "join c.servicio s where c.fecha between :inicio and :fin "
            + "group by s.idServicio, s.descripcion order by count(c) desc")
    java.util.List<Object[]> contarPorServicioEntreFechas(
            @org.springframework.data.repository.query.Param("inicio") java.time.LocalDate inicio,
            @org.springframework.data.repository.query.Param("fin") java.time.LocalDate fin);

    @org.springframework.data.jpa.repository.Query("select ts.descripcion, count(c) from Cita c "
            + "join c.servicio s join s.tipoServicio ts where c.fecha between :inicio and :fin "
            + "group by ts.idTipoServicio, ts.descripcion order by count(c) desc")
    java.util.List<Object[]> contarPorCategoriaEntreFechas(
            @org.springframework.data.repository.query.Param("inicio") java.time.LocalDate inicio,
            @org.springframework.data.repository.query.Param("fin") java.time.LocalDate fin);
}
