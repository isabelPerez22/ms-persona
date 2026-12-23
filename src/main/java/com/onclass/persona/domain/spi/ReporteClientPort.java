package com.onclass.persona.domain.spi;

import reactor.core.publisher.Mono;

public interface ReporteClientPort {

    /**
     * Inicia en segundo plano el conteo y su envío al servicio de reporte. Retorna sin esperar el resultado
     * y un fallo de cualquiera de los dos no llega a quien lo llama.
     *
     * @param cantidadPersonas total de inscritos en el bootcamp, no un incremento
     */
    void enviarCantidadInscritos(Long bootcampId, Mono<Long> cantidadPersonas);
}
