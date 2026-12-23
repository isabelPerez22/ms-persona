package com.onclass.persona.infrastructure.entrypoints.mapper;

import com.onclass.persona.domain.model.Inscripcion;
import com.onclass.persona.infrastructure.entrypoints.dto.InscripcionResponse;
import org.springframework.stereotype.Component;

@Component
public class InscripcionDtoMapper {

    public InscripcionResponse toResponse(Inscripcion inscripcion) {
        return new InscripcionResponse(
                inscripcion.personaId(), inscripcion.bootcampId(), inscripcion.fechaInscripcion());
    }
}
