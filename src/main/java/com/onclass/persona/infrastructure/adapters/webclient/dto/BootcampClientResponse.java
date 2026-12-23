package com.onclass.persona.infrastructure.adapters.webclient.dto;

import java.time.LocalDate;

public record BootcampClientResponse(Long id, String nombre, LocalDate fechaLanzamiento, Integer duracionSemanas) {
}
