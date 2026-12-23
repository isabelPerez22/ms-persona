package com.onclass.persona.domain.api;

import com.onclass.persona.domain.model.Inscripcion;
import reactor.core.publisher.Mono;

public interface InscripcionServicePort {

    Mono<Inscripcion> inscribir(Long personaId, Long bootcampId);
}
