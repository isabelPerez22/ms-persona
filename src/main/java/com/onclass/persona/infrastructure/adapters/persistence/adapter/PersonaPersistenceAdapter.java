package com.onclass.persona.infrastructure.adapters.persistence.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.model.Persona;
import com.onclass.persona.domain.spi.PersonaPersistencePort;
import com.onclass.persona.infrastructure.adapters.persistence.mapper.PersonaEntityMapper;
import com.onclass.persona.infrastructure.adapters.persistence.repository.PersonaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.NestedRuntimeException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class PersonaPersistenceAdapter implements PersonaPersistencePort {

    private final PersonaRepository personaRepository;
    private final PersonaEntityMapper personaEntityMapper;

    @Override
    public Mono<Persona> save(Persona persona) {
        return personaRepository.save(personaEntityMapper.toEntity(persona))
                .map(personaEntityMapper::toModel)
                // No se registra en el log: el mensaje de MySQL incluye el correo repetido
                .onErrorMap(DuplicateKeyException.class,
                        error -> new BusinessException(TechnicalMessage.PERSONA_ALREADY_EXISTS))
                .onErrorMap(NestedRuntimeException.class,
                        error -> ErrorPersistencia.aErrorInterno("guardar la persona", error));
    }

    @Override
    public Mono<Boolean> existsById(Long id) {
        return personaRepository.existsById(id)
                .onErrorMap(NestedRuntimeException.class,
                        error -> ErrorPersistencia.aErrorInterno("buscar la persona", error));
    }

    @Override
    public Mono<Boolean> existsByIdForUpdate(Long id) {
        return personaRepository.findIdForUpdate(id)
                .hasElement()
                .onErrorMap(NestedRuntimeException.class,
                        error -> ErrorPersistencia.aErrorInterno("bloquear la persona", error));
    }
}
