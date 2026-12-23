package com.onclass.persona.domain.model;

public record Persona(Long id, String nombre, String correo) {

    public static final int LONGITUD_MAXIMA_NOMBRE = 100;
    public static final int LONGITUD_MAXIMA_CORREO = 254;
}
