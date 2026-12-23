package com.onclass.persona.infrastructure.adapters.webclient.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** El timeout aplica a cada intento; la espera inicial crece con cada reintento. */
@Validated
@ConfigurationProperties("services.reporte")
public record ReporteClientProperties(@NotBlank String url, @NotNull Duration timeout,
                                      @Positive int reintentos, @NotNull Duration esperaInicial) {
}
