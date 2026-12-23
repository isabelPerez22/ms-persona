package com.onclass.persona.domain.usecase;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.model.Persona;
import com.onclass.persona.domain.spi.PersonaPersistencePort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonaUseCaseTest {

    private static final String NOMBRE = "Ana Gómez";
    private static final String CORREO = "ana.gomez@example.com";
    private static final String DOMINIO = "@example.com";

    @Mock
    private PersonaPersistencePort personaPersistencePort;

    @InjectMocks
    private PersonaUseCase useCase;

    @Test
    void registrarPersona_conDatosValidos_guardaSinEspaciosAlrededor() {
        // Given
        Persona guardada = new Persona(1L, NOMBRE, CORREO);
        when(personaPersistencePort.save(new Persona(null, NOMBRE, CORREO))).thenReturn(Mono.just(guardada));

        // When / Then
        StepVerifier.create(useCase.registrarPersona(new Persona(null, "  " + NOMBRE + " ", " " + CORREO + " ")))
                .expectNext(guardada)
                .verifyComplete();
    }

    @Test
    void registrarPersona_conLongitudesMaximas_guarda() {
        // Given
        Persona persona = new Persona(null, "a".repeat(100), "a".repeat(254 - DOMINIO.length()) + DOMINIO);
        when(personaPersistencePort.save(persona)).thenReturn(Mono.just(persona));

        // When / Then
        StepVerifier.create(useCase.registrarPersona(persona)).expectNext(persona).verifyComplete();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void registrarPersona_sinNombre_fallaSinGuardar(String nombre) {
        verificarRechazo(new Persona(null, nombre, CORREO), TechnicalMessage.INVALID_NOMBRE);
    }

    @Test
    void registrarPersona_conNombreDemasiadoLargo_fallaSinGuardar() {
        verificarRechazo(new Persona(null, "a".repeat(101), CORREO), TechnicalMessage.INVALID_NOMBRE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "ana", "ana@", "@example.com", "ana@example", "ana gomez@example.com",
            "ana@@example.com", "ana..gomez@example.com", "ana@.com"})
    void registrarPersona_conCorreoInvalido_fallaSinGuardar(String correo) {
        verificarRechazo(new Persona(null, NOMBRE, correo), TechnicalMessage.INVALID_CORREO);
    }

    @Test
    void registrarPersona_conCorreoDemasiadoLargo_fallaSinGuardar() {
        String correo = "a".repeat(255 - DOMINIO.length()) + DOMINIO;
        verificarRechazo(new Persona(null, NOMBRE, correo), TechnicalMessage.INVALID_CORREO);
    }

    private void verificarRechazo(Persona persona, TechnicalMessage esperado) {
        StepVerifier.create(useCase.registrarPersona(persona))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(esperado);
                })
                .verify();
        verifyNoInteractions(personaPersistencePort);
    }
}
