package com.onclass.persona.domain.model;

import java.time.LocalDateTime;

public record Inscripcion(Long personaId, Long bootcampId, LocalDateTime fechaInscripcion) {

    /** Bootcamps no finalizados en los que una persona puede estar inscrita al tiempo. */
    public static final int MAXIMO_BOOTCAMPS_ACTIVOS = 5;
}
