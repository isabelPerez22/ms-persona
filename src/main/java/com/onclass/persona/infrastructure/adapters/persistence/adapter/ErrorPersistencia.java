package com.onclass.persona.infrastructure.adapters.persistence.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.TechnicalException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedRuntimeException;

/** Convierte los errores de acceso a datos y de transacción de Spring, que comparten NestedRuntimeException. */
@Slf4j
final class ErrorPersistencia {

    private ErrorPersistencia() {
    }

    static TechnicalException aErrorInterno(String operacion, NestedRuntimeException error) {
        log.error("Falló la base de datos al {}", operacion, error);
        return new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
    }
}
