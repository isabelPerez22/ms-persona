package com.onclass.persona.domain.spi;

import com.onclass.persona.domain.model.Persona;
import reactor.core.publisher.Mono;

public interface PersonaPersistencePort {

    /**
     * Guarda la persona; si el correo ya está registrado, falla con PERSONA_ALREADY_EXISTS.
     */
    Mono<Persona> save(Persona persona);

    Mono<Boolean> existsById(Long id);

    /**
     * Indica si la persona existe y la bloquea hasta que termine la transacción en curso.
     */
    Mono<Boolean> existsByIdForUpdate(Long id);
}
