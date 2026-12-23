package com.onclass.persona.application.config;

import com.onclass.persona.infrastructure.adapters.webclient.config.BootcampClientProperties;
import com.onclass.persona.infrastructure.adapters.webclient.config.ReporteClientProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties({BootcampClientProperties.class, ReporteClientProperties.class})
public class WebClientConfig {

    @Bean
    public WebClient bootcampWebClient(WebClient.Builder webClientBuilder, BootcampClientProperties properties) {
        return webClientBuilder.baseUrl(properties.url()).build();
    }

    @Bean
    public WebClient reporteWebClient(WebClient.Builder webClientBuilder, ReporteClientProperties properties) {
        return webClientBuilder.baseUrl(properties.url()).build();
    }
}
