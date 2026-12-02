package com.example.petsuniverse.controller.api;

import com.example.petsuniverse.entity.Usuario;
import com.example.petsuniverse.service.UsuarioService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.ResponseEntity;
import com.example.petsuniverse.service.UsuarioService;

/**
 * API REST de {@link Usuario}: {@code /api/usuario}.
 */
@RestController
@RequestMapping("/api/usuario")
public class UsuarioApiController extends CrudApiController<Usuario> {
    private final UsuarioService usuarios;

    public UsuarioApiController(UsuarioService service) {
        super(service);
        this.usuarios = service;
    }

    @Override
    @DeleteMapping("/eliminar/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Integer id) {
        usuarios.deshabilitar(id);
        return ResponseEntity.noContent().build();
    }
}
