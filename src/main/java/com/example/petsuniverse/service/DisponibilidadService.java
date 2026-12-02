package com.example.petsuniverse.service;

import com.example.petsuniverse.entity.Disponibilidad;
import com.example.petsuniverse.repository.DisponibilidadRepository;
import com.example.petsuniverse.repository.VeterinarioHasDisponibilidadRepository;
import com.example.petsuniverse.repository.VeterinarioRepository;
import com.example.petsuniverse.entity.Veterinario;
import com.example.petsuniverse.entity.VeterinarioHasDisponibilidad;
import com.example.petsuniverse.entity.VeterinarioHasDisponibilidadId;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio de {@link Disponibilidad}.
 */
@Service
public class DisponibilidadService extends CrudService<Disponibilidad, Integer> {

    private final DisponibilidadRepository disponibilidades;
    private final VeterinarioHasDisponibilidadRepository asignaciones;
    private final VeterinarioRepository veterinarios;

    public DisponibilidadService(DisponibilidadRepository repository,
            VeterinarioHasDisponibilidadRepository asignaciones, VeterinarioRepository veterinarios) {
        super(repository);
        this.disponibilidades = repository;
        this.asignaciones = asignaciones;
        this.veterinarios = veterinarios;
    }

    @Transactional
    public void guardarHorarios(Integer id, List<Integer> diasSemana, Integer veterinarioId, LocalTime inicio, LocalTime fin) {
        if (diasSemana == null || diasSemana.isEmpty())
            throw new IllegalArgumentException("Selecciona al menos un día de la semana.");
        if (diasSemana.stream().anyMatch(dia -> dia == null || dia < 1 || dia > 7))
            throw new IllegalArgumentException("Los días deben estar entre 1 y 7.");
        List<Integer> dias = List.copyOf(new LinkedHashSet<>(diasSemana));
        if (inicio == null || fin == null || !fin.isAfter(inicio))
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio.");
        if (veterinarioId == null) throw new IllegalArgumentException("Selecciona un veterinario.");
        Veterinario veterinario = veterinarios.findById(veterinarioId)
                .orElseThrow(() -> new IllegalArgumentException("Selecciona un veterinario válido."));
        int indiceDia = 0;
        if (id != null) {
            Disponibilidad d = disponibilidades.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("El horario ya no existe."));
            List<VeterinarioHasDisponibilidad> anteriores = asignaciones.findByDisponibilidadId(id);
            asignaciones.deleteAll(anteriores);
            asignaciones.flush();
            d.setDiaSemana(dias.get(indiceDia++)); d.setHoraInicio(inicio); d.setHoraFin(fin);
            disponibilidades.save(d);
            asignar(veterinario, d);
        }
        for (; indiceDia < dias.size(); indiceDia++) {
            Disponibilidad d = new Disponibilidad();
            d.setDiaSemana(dias.get(indiceDia)); d.setHoraInicio(inicio); d.setHoraFin(fin);
            asignar(veterinario, disponibilidades.save(d));
        }
    }

    private void asignar(Veterinario veterinario, Disponibilidad disponibilidad) {
        VeterinarioHasDisponibilidad rel = new VeterinarioHasDisponibilidad();
        rel.setId(new VeterinarioHasDisponibilidadId(veterinario.getIdVeterinario(), disponibilidad.getIdDisponibilidad()));
        asignaciones.save(rel);
    }

    @Transactional
    public void eliminarHorario(Integer id) {
        asignaciones.deleteAll(asignaciones.findByDisponibilidadId(id));
        asignaciones.flush();
        disponibilidades.deleteById(id);
    }
}
