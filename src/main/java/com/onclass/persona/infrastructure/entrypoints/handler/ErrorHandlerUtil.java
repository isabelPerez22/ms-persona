package com.onclass.persona.infrastructure.entrypoints.handler;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.infrastructure.entrypoints.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Slf4j
@Component
public class ErrorHandlerUtil {

    public Mono<ServerResponse> handle(Throwable error) {
        if (error instanceof BusinessException businessException) {
            return buildResponse(businessException.getTechnicalMessage(), businessException.getMessage());
        }
        if (error instanceof TechnicalException technicalException) {
            return buildResponse(technicalException.getTechnicalMessage());
        }
        if (error instanceof ServerWebInputException || error instanceof UnsupportedMediaTypeStatusException) {
            // Solo el tipo: el mensaje puede traer partes del cuerpo, como el correo
            log.warn("Solicitud con cuerpo ilegible: {}", error.getClass().getSimpleName());
            return buildResponse(TechnicalMessage.INVALID_REQUEST);
        }
        log.error("Error no controlado", error);
        return buildResponse(TechnicalMessage.INTERNAL_ERROR);
    }

    private Mono<ServerResponse> buildResponse(TechnicalMessage technicalMessage) {
        return buildResponse(technicalMessage, technicalMessage.getMessage());
    }

    private Mono<ServerResponse> buildResponse(TechnicalMessage technicalMessage, String message) {
        return ServerResponse.status(technicalMessage.getHttpStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ErrorResponse(technicalMessage.getCode(), message, Instant.now()));
    }
}
