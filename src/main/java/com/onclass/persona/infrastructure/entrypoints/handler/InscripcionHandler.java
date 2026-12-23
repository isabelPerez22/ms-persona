package com.onclass.persona.infrastructure.entrypoints.handler;

import com.onclass.persona.domain.api.InscripcionServicePort;
import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.infrastructure.entrypoints.dto.InscripcionRequest;
import com.onclass.persona.infrastructure.entrypoints.mapper.InscripcionDtoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class InscripcionHandler {

    public static final String VARIABLE_PERSONA_ID = "personaId";

    private final InscripcionServicePort inscripcionServicePort;
    private final InscripcionDtoMapper inscripcionDtoMapper;
    private final ErrorHandlerUtil errorHandlerUtil;

    public Mono<ServerResponse> inscribir(ServerRequest request) {
        return leerPersonaId(request)
                .flatMap(personaId -> request.bodyToMono(InscripcionRequest.class)
                        .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                        .flatMap(cuerpo -> inscripcionServicePort.inscribir(personaId, cuerpo.bootcampId())))
                .doOnNext(inscripcion -> log.info("Persona {} inscrita en el bootcamp {}",
                        inscripcion.personaId(), inscripcion.bootcampId()))
                .map(inscripcionDtoMapper::toResponse)
                .flatMap(inscripcion -> ServerResponse.status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(inscripcion))
                .onErrorResume(errorHandlerUtil::handle);
    }

    private static Mono<Long> leerPersonaId(ServerRequest request) {
        return Mono.fromSupplier(() -> Long.valueOf(request.pathVariable(VARIABLE_PERSONA_ID)))
                .onErrorMap(NumberFormatException.class,
                        error -> new BusinessException(TechnicalMessage.INVALID_PERSONA_ID));
    }
}
