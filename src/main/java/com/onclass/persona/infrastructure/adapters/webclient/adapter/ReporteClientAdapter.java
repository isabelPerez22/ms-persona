package com.onclass.persona.infrastructure.adapters.webclient.adapter;

import com.onclass.persona.domain.spi.ReporteClientPort;
import com.onclass.persona.infrastructure.adapters.webclient.config.ReporteClientProperties;
import com.onclass.persona.infrastructure.adapters.webclient.dto.InscritosClientRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.util.concurrent.TimeoutException;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReporteClientAdapter implements ReporteClientPort {

    private static final String INSCRITOS_PATH = "/api/reportes/bootcamps/{bootcampId}/inscritos";

    private final WebClient reporteWebClient;
    private final ReporteClientProperties properties;

    /**
     * Única excepción a "sin subscribe()": la inscripción responde sin esperar a ms-reporte, así que nadie más
     * se suscribe a este envío. Por eso su error se maneja aquí.
     */
    @Override
    public void enviarCantidadInscritos(Long bootcampId, Mono<Long> cantidadPersonas) {
        cantidadPersonas
                .flatMap(cantidad -> enviar(bootcampId, cantidad))
                .subscribe(
                        respuesta -> log.info("Cantidad de inscritos enviada del bootcamp con id {}", bootcampId),
                        error -> log.error("No se pudo enviar la cantidad de inscritos del bootcamp con id {}",
                                bootcampId, error));
    }

    private Mono<?> enviar(Long bootcampId, Long cantidadPersonas) {
        return reporteWebClient.put()
                .uri(INSCRITOS_PATH, bootcampId)
                .bodyValue(new InscritosClientRequest(cantidadPersonas))
                .retrieve()
                .toBodilessEntity()
                .timeout(properties.timeout())
                .retryWhen(Retry.backoff(properties.reintentos(), properties.esperaInicial())
                        .filter(ReporteClientAdapter::esReintentable));
    }

    private static boolean esReintentable(Throwable error) {
        return error instanceof TimeoutException
                || error instanceof WebClientRequestException
                || error instanceof WebClientResponseException respuesta
                && respuesta.getStatusCode().is5xxServerError();
    }
}
