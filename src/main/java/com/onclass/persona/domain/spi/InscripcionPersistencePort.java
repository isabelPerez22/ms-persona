package com.onclass.persona.domain.spi;

import com.onclass.persona.domain.model.Inscripcion;
import reactor.core.publisher.Mono;

import java.util.Set;

public interface InscripcionPersistencePort {

    /**
     * Ids de los bootcamps en los que está inscrita la persona; vacío si no tiene inscripciones.
     */
    Mono<Set<Long>> findBootcampIdsByPersonaId(Long personaId);

    Mono<Long> countByBootcampId(Long bootcampId);

    Mono<Inscripcion> save(Inscripcion inscripcion);
}
