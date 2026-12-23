package com.onclass.persona.infrastructure.entrypoints.mapper;

import com.onclass.persona.domain.model.Persona;
import com.onclass.persona.infrastructure.entrypoints.dto.PersonaRequest;
import com.onclass.persona.infrastructure.entrypoints.dto.PersonaResponse;
import org.springframework.stereotype.Component;

@Component
public class PersonaDtoMapper {

    public Persona toModel(PersonaRequest request) {
        return new Persona(null, request.nombre(), request.correo());
    }

    public PersonaResponse toResponse(Persona persona) {
        return new PersonaResponse(persona.id(), persona.nombre(), persona.correo());
    }
}
