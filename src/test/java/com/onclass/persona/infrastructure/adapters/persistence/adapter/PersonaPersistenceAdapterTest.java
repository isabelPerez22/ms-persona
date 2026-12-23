package com.onclass.persona.infrastructure.adapters.persistence.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.domain.model.Persona;
import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaEntity;
import com.onclass.persona.infrastructure.adapters.persistence.mapper.PersonaEntityMapper;
import com.onclass.persona.infrastructure.adapters.persistence.repository.PersonaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class PersonaPersistenceAdapterTest {

    private static final Long ID = 1L;
    private static final String NOMBRE = "Ana";
    private static final String CORREO = "ana@example.com";
    private static final Persona PERSONA_NUEVA = new Persona(null, NOMBRE, CORREO);
    private static final PersonaEntity ENTITY_NUEVA = new PersonaEntity(null, NOMBRE, CORREO);
    private static final DataAccessResourceFailureException SIN_CONEXION =
            new DataAccessResourceFailureException("sin conexión");

    @Mock
    private PersonaRepository personaRepository;

    private PersonaPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new PersonaPersistenceAdapter(personaRepository, new PersonaEntityMapper());
    }

    @Test
    void save_retornaLaPersonaConSuId() {
        // Given
        when(personaRepository.save(ENTITY_NUEVA)).thenReturn(Mono.just(new PersonaEntity(ID, NOMBRE, CORREO)));

        // When / Then
        StepVerifier.create(adapter.save(PERSONA_NUEVA))
                .expectNext(new Persona(ID, NOMBRE, CORREO))
                .verifyComplete();
    }

    @Test
    void save_conCorreoRepetido_fallaSinRegistrarElCorreoEnElLog(CapturedOutput output) {
        // Given
        when(personaRepository.save(ENTITY_NUEVA))
                .thenReturn(Mono.error(new DuplicateKeyException("Duplicate entry '" + CORREO + "'")));

        // When / Then
        StepVerifier.create(adapter.save(PERSONA_NUEVA))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.PERSONA_ALREADY_EXISTS);
                })
                .verify();
        assertThat(output.getAll()).doesNotContain(CORREO);
    }

    @Test
    void save_cuandoFallaLaBase_fallaConErrorInterno() {
        // Given
        when(personaRepository.save(ENTITY_NUEVA)).thenReturn(Mono.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.save(PERSONA_NUEVA));
    }

    @Test
    void existsById_retornaLoQueIndicaElRepositorio() {
        // Given
        when(personaRepository.existsById(ID)).thenReturn(Mono.just(true));

        // When / Then
        StepVerifier.create(adapter.existsById(ID)).expectNext(true).verifyComplete();
    }

    @Test
    void existsById_cuandoFallaLaBase_fallaConErrorInterno() {
        // Given
        when(personaRepository.existsById(ID)).thenReturn(Mono.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.existsById(ID));
    }

    @Test
    void existsByIdForUpdate_indicaSiEncontroLaFila() {
        // Given
        when(personaRepository.findIdForUpdate(ID)).thenReturn(Mono.just(ID), Mono.empty());

        // When / Then
        StepVerifier.create(adapter.existsByIdForUpdate(ID)).expectNext(true).verifyComplete();
        StepVerifier.create(adapter.existsByIdForUpdate(ID)).expectNext(false).verifyComplete();
    }

    @Test
    void existsByIdForUpdate_cuandoFallaLaBase_fallaConErrorInterno() {
        // Given
        when(personaRepository.findIdForUpdate(ID)).thenReturn(Mono.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.existsByIdForUpdate(ID));
    }

    private static void verificarErrorInterno(Mono<?> resultado) {
        StepVerifier.create(resultado)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INTERNAL_ERROR);
                })
                .verify();
    }
}
