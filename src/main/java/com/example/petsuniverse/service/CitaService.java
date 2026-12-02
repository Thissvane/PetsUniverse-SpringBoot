package com.example.petsuniverse.service;

import com.example.petsuniverse.entity.Cita;
import com.example.petsuniverse.repository.CitaRepository;
import org.springframework.stereotype.Service;

/**
 * Lógica de negocio de {@link Cita}.
 */
@Service
public class CitaService extends CrudService<Cita, Integer> {
    private final CitaRepository citas;
    private final NotificacionCitaService notificaciones;

    public CitaService(CitaRepository repository, NotificacionCitaService notificaciones) {
        super(repository);
        this.citas = repository;
        this.notificaciones = notificaciones;
    }

    @Override
    public Cita guardar(Cita cita) {
        Cita anterior = cita.getIdCita() == null ? null : citas.findById(cita.getIdCita()).orElse(null);
        Cita guardada = super.guardar(cita);
        if (guardada.getIdCita() != null) {
            guardada = citas.findById(guardada.getIdCita()).orElse(guardada);
        }
        if (anterior == null) {
            notificaciones.enviarAvisoVeterinario(guardada, "Nueva cita asignada");
            return guardada;
        }

        boolean reasignada = !mismoVeterinario(anterior, guardada);
        if (reasignada) {
            notificaciones.enviarAvisoVeterinario(anterior, "Cita reasignada a otro profesional");
            notificaciones.enviarAvisoVeterinario(guardada, "Nueva cita asignada");
            return guardada;
        }

        boolean cancelada = estaCancelada(guardada) && !estaCancelada(anterior);
        if (cancelada) {
            notificaciones.enviarAvisoVeterinario(guardada, "Cita cancelada");
        } else if (!java.util.Objects.equals(anterior.getFecha(), guardada.getFecha())
                || !java.util.Objects.equals(anterior.getHora(), guardada.getHora())) {
            notificaciones.enviarAvisoVeterinario(guardada, "Cita reprogramada");
        } else if (!estado(anterior).equalsIgnoreCase(estado(guardada))) {
            notificaciones.enviarAvisoVeterinario(guardada, "Estado de cita actualizado");
        } else if (!mismoServicio(anterior, guardada) || !mismaMascota(anterior, guardada)) {
            notificaciones.enviarAvisoVeterinario(guardada, "Cita actualizada");
        }
        return guardada;
    }

    @Override
    public void eliminar(Integer id) {
        Cita anterior = citas.findById(id).orElse(null);
        super.eliminar(id);
        if (anterior != null) notificaciones.enviarAvisoVeterinario(anterior, "Cita cancelada");
    }

    private boolean mismoVeterinario(Cita a, Cita b) {
        Integer idA = a.getVeterinario() == null ? null : a.getVeterinario().getIdVeterinario();
        Integer idB = b.getVeterinario() == null ? null : b.getVeterinario().getIdVeterinario();
        return java.util.Objects.equals(idA, idB);
    }

    private boolean mismoServicio(Cita a, Cita b) {
        Integer idA = a.getServicio() == null ? null : a.getServicio().getIdServicio();
        Integer idB = b.getServicio() == null ? null : b.getServicio().getIdServicio();
        return java.util.Objects.equals(idA, idB);
    }

    private boolean mismaMascota(Cita a, Cita b) {
        Integer idA = a.getMascota() == null ? null : a.getMascota().getIdMascota();
        Integer idB = b.getMascota() == null ? null : b.getMascota().getIdMascota();
        return java.util.Objects.equals(idA, idB);
    }

    private boolean estaCancelada(Cita cita) {
        String nombre = estado(cita).toLowerCase(java.util.Locale.ROOT);
        return nombre.contains("cancel") || nombre.contains("anul");
    }

    private String estado(Cita cita) {
        return cita.getEstadoCita() == null || cita.getEstadoCita().getNombreEstado() == null
                ? "" : cita.getEstadoCita().getNombreEstado();
    }
}
