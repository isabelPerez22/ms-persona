package com.onclass.persona.infrastructure.entrypoints.handler;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.infrastructure.entrypoints.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Slf4j
@Component
public class ErrorHandlerUtil {

    public Mono<ServerResponse> handle(Throwable error) {
        TechnicalMessage technicalMessage;
        if (error instanceof BusinessException businessException) {
            technicalMessage = businessException.getTechnicalMessage();
        } else if (error instanceof TechnicalException technicalException) {
            technicalMessage = technicalException.getTechnicalMessage();
        } else {
            log.error("Error no controlado", error);
            technicalMessage = TechnicalMessage.INTERNAL_ERROR;
        }
        return buildResponse(technicalMessage);
    }

    private Mono<ServerResponse> buildResponse(TechnicalMessage technicalMessage) {
        ErrorResponse body = new ErrorResponse(
                technicalMessage.getCode(),
                technicalMessage.getMessage(),
                Instant.now());
        return ServerResponse.status(technicalMessage.getHttpStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body);
    }
}
