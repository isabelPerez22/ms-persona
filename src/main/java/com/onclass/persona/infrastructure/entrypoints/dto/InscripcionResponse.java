package com.onclass.persona.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Inscripción registrada")
public record InscripcionResponse(
        @Schema(example = "1") Long personaId,
        @Schema(example = "3") Long bootcampId,
        @Schema(description = "Fecha y hora sin zona, con precisión de segundos", type = "string",
                example = "2027-01-15T10:30:00")
        LocalDateTime fechaInscripcion) {
}
