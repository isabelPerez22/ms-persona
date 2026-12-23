package com.onclass.persona.domain.usecase;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.model.Bootcamp;
import com.onclass.persona.domain.model.Inscripcion;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Reglas para inscribirse en un bootcamp. Se reporta la primera que se incumpla:
 * existencia, finalización, máximo de bootcamps y cruce de fechas.
 */
final class InscripcionValidator {

    private InscripcionValidator() {
    }

    /**
     * @param encontrados el bootcamp solicitado y los ya inscritos, sin los que dejaron de existir
     */
    static Mono<Void> validar(Long bootcampId, List<Bootcamp> encontrados, LocalDate hoy) {
        return Mono.justOrEmpty(encontrados.stream().filter(bootcamp -> bootcamp.id().equals(bootcampId)).findFirst())
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.BOOTCAMP_NOT_FOUND)))
                .flatMap(nuevo -> Mono.justOrEmpty(buscarError(nuevo, excluir(nuevo, encontrados), hoy)))
                .flatMap(Mono::error);
    }

    private static Optional<BusinessException> buscarError(Bootcamp nuevo, List<Bootcamp> inscritos, LocalDate hoy) {
        if (nuevo.estaFinalizado(hoy)) {
            return Optional.of(new BusinessException(TechnicalMessage.BOOTCAMP_FINALIZADO));
        }
        if (contarActivos(inscritos, hoy) >= Inscripcion.MAXIMO_BOOTCAMPS_ACTIVOS) {
            return Optional.of(new BusinessException(TechnicalMessage.MAX_BOOTCAMPS));
        }
        return inscritos.stream()
                .filter(nuevo::seCruzaCon)
                .findFirst()
                .map(cruzado -> new BusinessException(TechnicalMessage.FECHAS_CRUZADAS, describir(cruzado)));
    }

    private static List<Bootcamp> excluir(Bootcamp nuevo, List<Bootcamp> bootcamps) {
        return bootcamps.stream()
                .filter(bootcamp -> !bootcamp.id().equals(nuevo.id()))
                .toList();
    }

    private static long contarActivos(List<Bootcamp> bootcamps, LocalDate hoy) {
        return bootcamps.stream()
                .filter(bootcamp -> !bootcamp.estaFinalizado(hoy))
                .count();
    }

    private static String describir(Bootcamp bootcamp) {
        return "%s (id %d)".formatted(bootcamp.nombre(), bootcamp.id());
    }
}
