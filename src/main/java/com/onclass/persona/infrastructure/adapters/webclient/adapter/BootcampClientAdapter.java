package com.onclass.persona.infrastructure.adapters.webclient.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.domain.model.Bootcamp;
import com.onclass.persona.domain.spi.BootcampClientPort;
import com.onclass.persona.infrastructure.adapters.webclient.config.BootcampClientProperties;
import com.onclass.persona.infrastructure.adapters.webclient.dto.BootcampClientResponse;
import com.onclass.persona.infrastructure.adapters.webclient.mapper.BootcampClientMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Consulta de bootcamps en ms-bootcamp. Ese servicio omite los ids inexistentes en lugar de responder 404, así que
 * cualquier estado de error, timeout o fallo de conexión significa que no está disponible.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BootcampClientAdapter implements BootcampClientPort {

    private static final String BOOTCAMPS_DETALLE_PATH = "/api/bootcamps/detalle";
    private static final String PARAMETRO_IDS = "ids";
    private static final String SEPARADOR_IDS = ",";

    private final WebClient bootcampWebClient;
    private final BootcampClientProperties properties;
    private final BootcampClientMapper bootcampClientMapper;

    @Override
    public Mono<List<Bootcamp>> findAllByIds(Set<Long> ids) {
        return bootcampWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(BOOTCAMPS_DETALLE_PATH)
                        .queryParam(PARAMETRO_IDS, unirIds(ids))
                        .build())
                .retrieve()
                .bodyToFlux(BootcampClientResponse.class)
                .map(bootcampClientMapper::toModel)
                .collectList()
                .timeout(properties.timeout())
                .onErrorMap(BootcampClientAdapter::aServicioNoDisponible);
    }

    private static String unirIds(Set<Long> ids) {
        return ids.stream()
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
    }

    private static TechnicalException aServicioNoDisponible(Throwable error) {
        log.error("Falló la consulta de bootcamps en ms-bootcamp", error);
        return new TechnicalException(TechnicalMessage.BOOTCAMP_SERVICE_ERROR);
    }
}
