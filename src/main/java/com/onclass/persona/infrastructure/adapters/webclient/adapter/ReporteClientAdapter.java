package com.onclass.persona.infrastructure.adapters.webclient.adapter;

import com.onclass.persona.domain.spi.ReporteClientPort;
import org.springframework.stereotype.Component;

@Component
public class ReporteClientAdapter implements ReporteClientPort {

    // TODO: al implementar las llamadas con WebClient, un fallo hacia reporte NO debe propagarse:
    //  .doOnError(e -> log.warn("Fallo al notificar al servicio de reporte: {}", e.getMessage()))
    //  .onErrorResume(e -> Mono.empty())
}
