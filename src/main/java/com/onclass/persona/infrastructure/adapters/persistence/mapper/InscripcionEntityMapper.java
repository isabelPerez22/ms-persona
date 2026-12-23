package com.onclass.persona.infrastructure.adapters.persistence.mapper;

import com.onclass.persona.domain.model.Inscripcion;
import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaBootcampEntity;
import org.springframework.stereotype.Component;

@Component
public class InscripcionEntityMapper {

    public PersonaBootcampEntity toEntity(Inscripcion inscripcion) {
        return new PersonaBootcampEntity(
                inscripcion.personaId(), inscripcion.bootcampId(), inscripcion.fechaInscripcion());
    }

    public Inscripcion toModel(PersonaBootcampEntity entity) {
        return new Inscripcion(entity.personaId(), entity.bootcampId(), entity.fechaInscripcion());
    }
}
