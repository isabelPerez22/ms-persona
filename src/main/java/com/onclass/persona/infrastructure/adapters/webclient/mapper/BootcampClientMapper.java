package com.onclass.persona.infrastructure.adapters.webclient.mapper;

import com.onclass.persona.domain.model.Bootcamp;
import com.onclass.persona.infrastructure.adapters.webclient.dto.BootcampClientResponse;
import org.springframework.stereotype.Component;

@Component
public class BootcampClientMapper {

    public Bootcamp toModel(BootcampClientResponse response) {
        return new Bootcamp(response.id(), response.nombre(), response.fechaLanzamiento(), response.duracionSemanas());
    }
}
