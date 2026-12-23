package com.onclass.persona.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TechnicalMessage {

    INVALID_REQUEST("PER-400", "La solicitud no es válida", 400),
    PERSONA_ALREADY_EXISTS("PER-409-1", "Ya existe una persona con ese correo", 409),
    PERSONA_YA_INSCRITA("PER-409-2", "La persona ya está inscrita en este bootcamp", 409),
    MAX_BOOTCAMPS("PER-409-3", "La persona alcanzó el máximo de 5 bootcamps", 409),
    FECHAS_CRUZADAS("PER-409-4", "El bootcamp se cruza en fechas con otro inscrito", 409),
    INSCRIPCIONES_MODIFICADAS("PER-409-5",
            "Las inscripciones de la persona cambiaron durante la solicitud, intenta de nuevo", 409),
    BOOTCAMP_FINALIZADO("PER-409-6", "El bootcamp ya finalizó y no admite inscripciones", 409),
    INVALID_NOMBRE("PER-400-1", "El nombre es obligatorio y máximo 100 caracteres", 400),
    INVALID_CORREO("PER-400-2", "El correo es obligatorio, debe ser válido y máximo 254 caracteres", 400),
    INVALID_EDAD("PER-400-3", "La edad es obligatoria y debe ser positiva", 400),
    INVALID_PERSONA_ID("PER-400-4", "El id de la persona debe ser numérico", 400),
    INVALID_BOOTCAMP_ID("PER-400-5", "El id del bootcamp es obligatorio", 400),
    PERSONA_NOT_FOUND("PER-404-1", "Persona no encontrada", 404),
    BOOTCAMP_NOT_FOUND("PER-404-2", "Bootcamp no encontrado", 404),
    BOOTCAMP_SERVICE_ERROR("PER-503-1", "Error al comunicarse con el servicio de bootcamp", 503),
    REPORTE_SERVICE_ERROR("PER-503-2", "Error al comunicarse con el servicio de reporte", 503),
    INTERNAL_ERROR("PER-500", "Error interno del servicio", 500);

    private final String code;
    private final String message;
    private final int httpStatus;
}
