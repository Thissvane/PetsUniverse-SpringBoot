package com.example.petsuniverse.service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formato de hora de 12 horas para las vistas en español. */
public final class FormatoHora {
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("h:mm", new Locale("es", "CO"));

    private FormatoHora() { }

    public static String formato(LocalTime hora) {
        if (hora == null) return "";
        return hora.format(HORA) + (hora.getHour() < 12 ? " a. m." : " p. m.");
    }
}
