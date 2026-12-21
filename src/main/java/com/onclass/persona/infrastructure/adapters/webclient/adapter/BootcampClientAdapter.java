package com.onclass.persona.infrastructure.adapters.webclient.adapter;

import com.onclass.persona.domain.spi.BootcampClientPort;
import org.springframework.stereotype.Component;

@Component
public class BootcampClientAdapter implements BootcampClientPort {

    // TODO: al implementar las llamadas con WebClient, mapear errores así:
    //  - 404 -> BusinessException(TechnicalMessage.BOOTCAMP_NOT_FOUND)
    //  - 5xx o timeout (TimeoutException / WebClientRequestException)
    //        -> TechnicalException(TechnicalMessage.BOOTCAMP_SERVICE_ERROR)
    //  Ej: .onStatus(s -> s.value() == 404, r -> Mono.error(new BusinessException(BOOTCAMP_NOT_FOUND)))
    //      .onStatus(HttpStatusCode::is5xxServerError, r -> Mono.error(new TechnicalException(BOOTCAMP_SERVICE_ERROR)))
    //      .timeout(Duration.ofSeconds(n))
    //      .onErrorMap(e -> !(e instanceof BusinessException || e instanceof TechnicalException),
    //                  e -> new TechnicalException(BOOTCAMP_SERVICE_ERROR))
}
