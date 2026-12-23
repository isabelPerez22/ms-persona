package com.onclass.persona.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Bootcamp en el que se inscribe la persona")
public record InscripcionRequest(
        @Schema(description = "Id del bootcamp", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
        Long bootcampId) {
}
