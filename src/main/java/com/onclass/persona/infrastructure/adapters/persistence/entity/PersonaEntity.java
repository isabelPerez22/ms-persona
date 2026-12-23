package com.onclass.persona.infrastructure.adapters.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("personas")
public record PersonaEntity(@Id Long id, String nombre, String correo) {
}
