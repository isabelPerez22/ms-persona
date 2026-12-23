package com.onclass.persona.domain.spi;

import com.onclass.persona.domain.model.Bootcamp;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

public interface BootcampClientPort {

    /**
     * Consulta los bootcamps en una sola llamada; los ids que no existen se omiten.
     */
    Mono<List<Bootcamp>> findAllByIds(Set<Long> ids);
}
