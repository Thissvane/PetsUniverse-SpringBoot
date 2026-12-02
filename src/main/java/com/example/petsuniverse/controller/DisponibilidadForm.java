package com.example.petsuniverse.controller;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
public class DisponibilidadForm {
    private Integer idDisponibilidad;
    @NotEmpty(message = "Selecciona al menos un día de la semana.")
    private List<@NotNull @Min(value = 1, message = "El día debe estar entre 1 y 7.")
            @Max(value = 7, message = "El día debe estar entre 1 y 7.") Integer> diasSemana = new ArrayList<>();
    private Integer veterinarioId;
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFin;
}
