package com.onclass.persona.infrastructure.adapters.persistence.adapter;

import com.onclass.persona.domain.spi.TransaccionPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class TransaccionAdapter implements TransaccionPort {

    private final TransactionalOperator transactionalOperator;

    @Override
    public <T> Mono<T> ejecutar(Mono<T> operacion) {
        return transactionalOperator.transactional(operacion)
                .onErrorMap(TransactionException.class,
                        error -> ErrorPersistencia.aErrorInterno("ejecutar la transacción", error));
    }
}
