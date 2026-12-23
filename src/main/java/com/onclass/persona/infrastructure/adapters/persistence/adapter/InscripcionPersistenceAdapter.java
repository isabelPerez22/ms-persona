package com.onclass.persona.infrastructure.adapters.persistence.adapter;

import com.onclass.persona.domain.model.Inscripcion;
import com.onclass.persona.domain.spi.InscripcionPersistencePort;
import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaBootcampEntity;
import com.onclass.persona.infrastructure.adapters.persistence.mapper.InscripcionEntityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.NestedRuntimeException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class InscripcionPersistenceAdapter implements InscripcionPersistencePort {

    private static final String PERSONA_ID = "personaId";
    private static final String BOOTCAMP_ID = "bootcampId";

    private final R2dbcEntityOperations entityOperations;
    private final InscripcionEntityMapper inscripcionEntityMapper;

    @Override
    public Mono<Set<Long>> findBootcampIdsByPersonaId(Long personaId) {
        Query porPersona = Query.query(Criteria.where(PERSONA_ID).is(personaId));
        return entityOperations.select(porPersona, PersonaBootcampEntity.class)
                .map(PersonaBootcampEntity::bootcampId)
                .collect(Collectors.toUnmodifiableSet())
                .onErrorMap(NestedRuntimeException.class,
                        error -> ErrorPersistencia.aErrorInterno("buscar las inscripciones", error));
    }

    @Override
    public Mono<Long> countByBootcampId(Long bootcampId) {
        Query porBootcamp = Query.query(Criteria.where(BOOTCAMP_ID).is(bootcampId));
        return entityOperations.count(porBootcamp, PersonaBootcampEntity.class)
                .onErrorMap(NestedRuntimeException.class,
                        error -> ErrorPersistencia.aErrorInterno("contar los inscritos", error));
    }

    @Override
    public Mono<Inscripcion> save(Inscripcion inscripcion) {
        return entityOperations.insert(inscripcionEntityMapper.toEntity(inscripcion))
                .map(inscripcionEntityMapper::toModel)
                .onErrorMap(NestedRuntimeException.class,
                        error -> ErrorPersistencia.aErrorInterno("guardar la inscripción", error));
    }
}
