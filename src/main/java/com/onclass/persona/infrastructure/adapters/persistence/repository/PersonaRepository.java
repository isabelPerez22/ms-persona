package com.onclass.persona.infrastructure.adapters.persistence.repository;

import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

public interface PersonaRepository extends R2dbcRepository<PersonaEntity, Long> {
}
