package com.onclass.persona.domain.spi;

import reactor.core.publisher.Mono;

public interface TransaccionPort {

    /**
     * Ejecuta la operación en una transacción: confirma si termina bien y revierte si emite un error.
     */
    <T> Mono<T> ejecutar(Mono<T> operacion);
}
