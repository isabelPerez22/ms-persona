package com.onclass.persona.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Persona registrada")
public record PersonaResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Ana Gómez") String nombre,
        @Schema(example = "ana.gomez@example.com") String correo) {
}
