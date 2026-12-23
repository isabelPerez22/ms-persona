package com.onclass.persona.infrastructure.entrypoints.dto;

import com.onclass.persona.domain.model.Persona;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos para registrar una persona")
public record PersonaRequest(
        @Schema(description = "Nombre de la persona", example = "Ana Gómez",
                maxLength = Persona.LONGITUD_MAXIMA_NOMBRE, requiredMode = Schema.RequiredMode.REQUIRED)
        String nombre,
        @Schema(description = "Correo de la persona, único", example = "ana.gomez@example.com",
                maxLength = Persona.LONGITUD_MAXIMA_CORREO, requiredMode = Schema.RequiredMode.REQUIRED)
        String correo) {
}
