package com.example.petsuniverse.service;

/** Política compartida para todas las contraseñas nuevas o actualizadas. */
public final class PoliticaClave {
    private static final String PATRON = "^(?=.*\\p{Lu})(?=.*\\p{Ll})(?=.*\\p{Nd})(?=.*[^\\p{L}\\p{N}\\s])[^\\s]{12,72}$";

    private PoliticaClave() { }

    public static boolean esValida(String clave) {
        return clave != null && clave.matches(PATRON);
    }

    public static String mensaje() {
        return "Usa entre 12 y 72 caracteres, con mayúscula, minúscula, número y símbolo.";
    }
}
