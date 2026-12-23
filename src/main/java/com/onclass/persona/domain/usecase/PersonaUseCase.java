package com.onclass.persona.domain.usecase;

import com.onclass.persona.domain.api.PersonaServicePort;
import com.onclass.persona.domain.model.Persona;
import com.onclass.persona.domain.spi.PersonaPersistencePort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
public class PersonaUseCase implements PersonaServicePort {

    private final PersonaPersistencePort personaPersistencePort;

    @Override
    public Mono<Persona> registrarPersona(Persona persona) {
        return PersonaValidator.validar(normalizar(persona))
                .flatMap(personaPersistencePort::save);
    }

    private static Persona normalizar(Persona persona) {
        return new Persona(persona.id(), recortar(persona.nombre()), recortar(persona.correo()));
    }

    private static String recortar(String valor) {
        return valor == null ? null : valor.trim();
    }
}
