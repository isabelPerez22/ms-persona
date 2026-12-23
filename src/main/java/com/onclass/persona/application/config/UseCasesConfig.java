package com.onclass.persona.application.config;

import com.onclass.persona.domain.api.InscripcionServicePort;
import com.onclass.persona.domain.api.PersonaServicePort;
import com.onclass.persona.domain.spi.BootcampClientPort;
import com.onclass.persona.domain.spi.InscripcionPersistencePort;
import com.onclass.persona.domain.spi.PersonaPersistencePort;
import com.onclass.persona.domain.spi.ReporteClientPort;
import com.onclass.persona.domain.spi.TransaccionPort;
import com.onclass.persona.domain.usecase.InscripcionUseCase;
import com.onclass.persona.domain.usecase.PersonaUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class UseCasesConfig {

    @Bean
    public PersonaServicePort personaServicePort(PersonaPersistencePort personaPersistencePort) {
        return new PersonaUseCase(personaPersistencePort);
    }

    @Bean
    public InscripcionServicePort inscripcionServicePort(PersonaPersistencePort personaPersistencePort,
                                                         InscripcionPersistencePort inscripcionPersistencePort,
                                                         BootcampClientPort bootcampClientPort,
                                                         TransaccionPort transaccionPort,
                                                         ReporteClientPort reporteClientPort,
                                                         Clock clock) {
        return new InscripcionUseCase(personaPersistencePort, inscripcionPersistencePort, bootcampClientPort,
                transaccionPort, reporteClientPort, clock);
    }
}
