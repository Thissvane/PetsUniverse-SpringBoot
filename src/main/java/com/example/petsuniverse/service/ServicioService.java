package com.example.petsuniverse.service;

import com.example.petsuniverse.entity.Servicio;
import com.example.petsuniverse.repository.ServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio de {@link Servicio}.
 */
@Service
public class ServicioService extends CrudService<Servicio, Integer> {
    private final ServicioRepository servicioRepository;

    public ServicioService(ServicioRepository repository) {
        super(repository);
        this.servicioRepository = repository;
    }

    public java.util.List<Servicio> serviciosPublicos() {
        return servicioRepository.findByEstadoTrueOrderByDescripcionAsc().stream()
                .filter(CatalogoServicios::visibleParaClientes).toList();
    }

    public java.util.List<Servicio> serviciosAdministrables() {
        return CatalogoServicios.unicosParaAdministrar(servicioRepository.findAll());
    }

    @Override
    @Transactional
    public Servicio guardar(Servicio servicio) {
        int index = CatalogoServicios.indice(servicio.getDescripcion());
        if (index >= 0) {
            boolean duplicate = servicioRepository.findAll().stream().anyMatch(existing ->
                    !java.util.Objects.equals(existing.getIdServicio(), servicio.getIdServicio())
                    && CatalogoServicios.indice(existing.getDescripcion()) == index);
            if (duplicate) throw new IllegalArgumentException("Ese servicio del catálogo ya existe; edita el registro actual.");
        }
        return servicioRepository.save(servicio);
    }
}
