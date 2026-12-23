package com.onclass.persona.domain.usecase;

import com.onclass.persona.domain.api.InscripcionServicePort;
import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.model.Inscripcion;
import com.onclass.persona.domain.spi.BootcampClientPort;
import com.onclass.persona.domain.spi.InscripcionPersistencePort;
import com.onclass.persona.domain.spi.PersonaPersistencePort;
import com.onclass.persona.domain.spi.ReporteClientPort;
import com.onclass.persona.domain.spi.TransaccionPort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;

@RequiredArgsConstructor
public class InscripcionUseCase implements InscripcionServicePort {

    private final PersonaPersistencePort personaPersistencePort;
    private final InscripcionPersistencePort inscripcionPersistencePort;
    private final BootcampClientPort bootcampClientPort;
    private final TransaccionPort transaccionPort;
    private final ReporteClientPort reporteClientPort;
    private final Clock clock;

    @Override
    public Mono<Inscripcion> inscribir(Long personaId, Long bootcampId) {
        if (bootcampId == null) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_BOOTCAMP_ID));
        }
        return exigirPersona(personaPersistencePort.existsById(personaId))
                .then(Mono.defer(() -> inscripcionPersistencePort.findBootcampIdsByPersonaId(personaId)))
                .flatMap(inscritos -> validarInscripcion(bootcampId, inscritos)
                        .then(Mono.defer(() -> transaccionPort.ejecutar(
                                guardarSiNadaCambio(personaId, bootcampId, inscritos)))))
                // La transacción emite después del commit, así que el conteo ya incluye esta inscripción
                .doOnNext(inscripcion -> reporteClientPort.enviarCantidadInscritos(
                        bootcampId, inscripcionPersistencePort.countByBootcampId(bootcampId)));
    }

    // La llamada HTTP ocurre aquí, antes de abrir la transacción, para no retener el bloqueo mientras responde.
    private Mono<Void> validarInscripcion(Long bootcampId, Set<Long> inscritos) {
        if (inscritos.contains(bootcampId)) {
            return Mono.error(new BusinessException(TechnicalMessage.PERSONA_YA_INSCRITA));
        }
        return bootcampClientPort.findAllByIds(agregar(bootcampId, inscritos))
                .flatMap(bootcamps -> InscripcionValidator.validar(bootcampId, bootcamps, LocalDate.now(clock)));
    }

    // Las reglas se validaron con las inscripciones leídas antes del bloqueo: si ya no son las mismas, no se guarda.
    private Mono<Inscripcion> guardarSiNadaCambio(Long personaId, Long bootcampId, Set<Long> inscritosValidados) {
        return exigirPersona(personaPersistencePort.existsByIdForUpdate(personaId))
                .then(Mono.defer(() -> inscripcionPersistencePort.findBootcampIdsByPersonaId(personaId)))
                .filter(inscritosValidados::equals)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INSCRIPCIONES_MODIFICADAS)))
                .flatMap(inscritos -> inscripcionPersistencePort.save(
                        new Inscripcion(personaId, bootcampId, obtenerFechaActual())));
    }

    private static Mono<Void> exigirPersona(Mono<Boolean> existePersona) {
        return existePersona.flatMap(existe -> existe
                ? Mono.empty()
                : Mono.error(new BusinessException(TechnicalMessage.PERSONA_NOT_FOUND)));
    }

    private static Set<Long> agregar(Long bootcampId, Set<Long> inscritos) {
        Set<Long> ids = new HashSet<>(inscritos);
        ids.add(bootcampId);
        return ids;
    }

    private LocalDateTime obtenerFechaActual() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
