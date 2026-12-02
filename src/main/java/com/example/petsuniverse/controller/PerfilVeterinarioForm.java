package com.example.petsuniverse.controller;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

/** Campos que un veterinario puede modificar desde su propio perfil. */
@Getter
@Setter
public class PerfilVeterinarioForm {
    @NotBlank @Size(max = 45)
    private String nombre;

    @NotBlank @Size(max = 45)
    private String apellido;

    @NotBlank @Email @Size(max = 45)
    private String email;

    @NotBlank @Pattern(regexp = "\\d{10}", message = "Ingresa un celular de 10 dígitos.")
    private String telefono;

    @NotBlank @Size(max = 20)
    private String documento;

    @NotNull
    private Integer tipoDocumentoId;

    @NotBlank @Size(max = 45)
    private String licencia;

    private MultipartFile firmaPdf;
}
