package com.onclass.persona.application.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Clock;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class ClockConfigTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(ClockConfig.class);

    @Test
    void clock_usaLaZonaConfiguradaYNoLaDelServidor() {
        contextRunner.withPropertyValues("app.zona-horaria=Asia/Tokyo")
                .run(contexto -> assertThat(contexto.getBean(Clock.class).getZone()).isEqualTo(ZoneId.of("Asia/Tokyo")));
    }

    @Test
    void clock_conZonaInvalida_impideArrancar() {
        contextRunner.withPropertyValues("app.zona-horaria=No/Existe")
                .run(contexto -> assertThat(contexto).hasFailed());
    }
}
