package com.onclass.persona.infrastructure.entrypoints.handler;

import com.onclass.persona.domain.api.PersonaServicePort;
import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.infrastructure.entrypoints.dto.PersonaRequest;
import com.onclass.persona.infrastructure.entrypoints.mapper.PersonaDtoMapper;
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
public class PersonaHandler {

    private final PersonaServicePort personaServicePort;
    private final PersonaDtoMapper personaDtoMapper;
    private final ErrorHandlerUtil errorHandlerUtil;

    public Mono<ServerResponse> registrarPersona(ServerRequest request) {
        return request.bodyToMono(PersonaRequest.class)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(personaDtoMapper::toModel)
                .flatMap(personaServicePort::registrarPersona)
                .doOnNext(persona -> log.info("Persona registrada con id {}", persona.id()))
                .map(personaDtoMapper::toResponse)
                .flatMap(persona -> ServerResponse.status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(persona))
                .onErrorResume(errorHandlerUtil::handle);
    }
}
