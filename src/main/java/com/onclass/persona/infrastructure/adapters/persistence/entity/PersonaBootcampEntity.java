package com.onclass.persona.infrastructure.adapters.persistence.entity;

import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

/** Sin {@code @Id}: la llave primaria es compuesta y las filas solo se insertan. */
@Table("persona_bootcamp")
public record PersonaBootcampEntity(Long personaId, Long bootcampId, LocalDateTime fechaInscripcion) {
}
