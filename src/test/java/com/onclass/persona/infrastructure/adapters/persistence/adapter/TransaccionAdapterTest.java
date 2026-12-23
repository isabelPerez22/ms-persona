package com.onclass.persona.infrastructure.adapters.persistence.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.TechnicalException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransaccionAdapterTest {

    private static final Mono<String> OPERACION = Mono.just("resultado");

    @Mock
    private TransactionalOperator transactionalOperator;

    @InjectMocks
    private TransaccionAdapter adapter;

    @Test
    void ejecutar_retornaElResultadoDeLaOperacionTransaccional() {
        // Given
        when(transactionalOperator.transactional(OPERACION)).thenReturn(OPERACION);

        // When / Then
        StepVerifier.create(adapter.ejecutar(OPERACION)).expectNext("resultado").verifyComplete();
    }

    @Test
    void ejecutar_cuandoFallaLaTransaccion_fallaConErrorInterno() {
        // Given
        when(transactionalOperator.transactional(OPERACION))
                .thenReturn(Mono.error(new CannotCreateTransactionException("sin conexión")));

        // When / Then
        StepVerifier.create(adapter.ejecutar(OPERACION))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INTERNAL_ERROR);
                })
                .verify();
    }
}
