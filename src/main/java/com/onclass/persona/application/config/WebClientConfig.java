package com.onclass.persona.application.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WebClientConfig {

    @Value("${services.bootcamp.url}")
    private String bootcampUrl;

    @Value("${services.reporte.url}")
    private String reporteUrl;
}
