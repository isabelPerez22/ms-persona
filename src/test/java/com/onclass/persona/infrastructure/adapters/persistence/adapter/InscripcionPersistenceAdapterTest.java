package com.onclass.persona.infrastructure.adapters.persistence.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.domain.model.Inscripcion;
import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaBootcampEntity;
import com.onclass.persona.infrastructure.adapters.persistence.mapper.InscripcionEntityMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.data.relational.core.query.Query;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscripcionPersistenceAdapterTest {

    private static final Long PERSONA_ID = 1L;
    private static final LocalDateTime FECHA = LocalDateTime.of(2027, 1, 10, 21, 30, 15);
    private static final Inscripcion INSCRIPCION = new Inscripcion(PERSONA_ID, 3L, FECHA);
    private static final PersonaBootcampEntity ENTITY = new PersonaBootcampEntity(PERSONA_ID, 3L, FECHA);
    private static final DataAccessResourceFailureException SIN_CONEXION =
            new DataAccessResourceFailureException("sin conexión");

    @Mock
    private R2dbcEntityOperations entityOperations;

    private InscripcionPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new InscripcionPersistenceAdapter(entityOperations, new InscripcionEntityMapper());
    }

    @Test
    void findBootcampIdsByPersonaId_reuneLosIds() {
        // Given
        simularInscripciones(Flux.just(ENTITY, new PersonaBootcampEntity(PERSONA_ID, 4L, FECHA)));

        // When / Then
        StepVerifier.create(adapter.findBootcampIdsByPersonaId(PERSONA_ID))
                .expectNext(Set.of(3L, 4L))
                .verifyComplete();
    }

    @Test
    void findBootcampIdsByPersonaId_sinInscripciones_retornaVacio() {
        // Given
        simularInscripciones(Flux.empty());

        // When / Then
        StepVerifier.create(adapter.findBootcampIdsByPersonaId(PERSONA_ID)).expectNext(Set.of()).verifyComplete();
    }

    @Test
    void findBootcampIdsByPersonaId_cuandoFallaLaBase_fallaConErrorInterno() {
        // Given
        simularInscripciones(Flux.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.findBootcampIdsByPersonaId(PERSONA_ID));
    }

    @Test
    void countByBootcampId_retornaElTotal() {
        // Given
        simularConteo(Mono.just(8L));

        // When / Then
        StepVerifier.create(adapter.countByBootcampId(3L)).expectNext(8L).verifyComplete();
    }

    @Test
    void countByBootcampId_cuandoFallaLaBase_fallaConErrorInterno() {
        // Given
        simularConteo(Mono.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.countByBootcampId(3L));
    }

    @Test
    void save_retornaLaInscripcionGuardada() {
        // Given
        when(entityOperations.insert(ENTITY)).thenReturn(Mono.just(ENTITY));

        // When / Then
        StepVerifier.create(adapter.save(INSCRIPCION)).expectNext(INSCRIPCION).verifyComplete();
    }

    @Test
    void save_cuandoFallaLaBase_fallaConErrorInterno() {
        // Given
        when(entityOperations.insert(ENTITY)).thenReturn(Mono.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.save(INSCRIPCION));
    }

    private void simularInscripciones(Flux<PersonaBootcampEntity> inscripciones) {
        when(entityOperations.select(any(Query.class), eq(PersonaBootcampEntity.class))).thenReturn(inscripciones);
    }

    private void simularConteo(Mono<Long> total) {
        when(entityOperations.count(any(Query.class), eq(PersonaBootcampEntity.class))).thenReturn(total);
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
