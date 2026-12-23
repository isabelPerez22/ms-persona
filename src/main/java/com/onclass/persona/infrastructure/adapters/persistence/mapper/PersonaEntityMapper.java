package com.onclass.persona.infrastructure.adapters.persistence.mapper;

import com.onclass.persona.domain.model.Persona;
import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaEntity;
import org.springframework.stereotype.Component;

@Component
public class PersonaEntityMapper {

    public PersonaEntity toEntity(Persona persona) {
        return new PersonaEntity(persona.id(), persona.nombre(), persona.correo());
    }

    public Persona toModel(PersonaEntity entity) {
        return new Persona(entity.id(), entity.nombre(), entity.correo());
    }
}
