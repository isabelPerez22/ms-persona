package com.onclass.persona.infrastructure.adapters.persistence.repository;

import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Mono;

public interface PersonaRepository extends R2dbcRepository<PersonaEntity, Long> {

    @Query("SELECT id FROM personas WHERE id = :id FOR UPDATE")
    Mono<Long> findIdForUpdate(Long id);
}
