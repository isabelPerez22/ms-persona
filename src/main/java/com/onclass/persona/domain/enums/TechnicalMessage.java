package com.onclass.persona.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TechnicalMessage {

    PERSONA_ALREADY_EXISTS("PER-409-1", "Ya existe una persona con ese correo", 409),
    PERSONA_YA_INSCRITA("PER-409-2", "La persona ya está inscrita en este bootcamp", 409),
    INVALID_NOMBRE("PER-400-1", "El nombre es obligatorio", 400),
    INVALID_CORREO("PER-400-2", "El correo es obligatorio y debe ser válido", 400),
    INVALID_EDAD("PER-400-3", "La edad es obligatoria y debe ser positiva", 400),
    MAX_BOOTCAMPS("PER-400-4", "La persona alcanzó el máximo de 5 bootcamps", 400),
    FECHAS_CRUZADAS("PER-400-5", "El bootcamp se cruza en fechas con otro inscrito", 400),
    PERSONA_NOT_FOUND("PER-404-1", "Persona no encontrada", 404),
    BOOTCAMP_NOT_FOUND("PER-404-2", "Bootcamp no encontrado", 404),
    BOOTCAMP_SERVICE_ERROR("PER-503-1", "Error al comunicarse con el servicio de bootcamp", 503),
    REPORTE_SERVICE_ERROR("PER-503-2", "Error al comunicarse con el servicio de reporte", 503),
    INTERNAL_ERROR("PER-500", "Error interno del servicio", 500);

    private final String code;
    private final String message;
    private final int httpStatus;
}
