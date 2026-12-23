package com.onclass.persona.domain.usecase;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.model.Persona;
import reactor.core.publisher.Mono;

import java.util.regex.Pattern;

final class PersonaValidator {

    private static final Pattern FORMATO_CORREO = Pattern.compile(
            "[A-Za-z0-9_%+'-]+(?:\\.[A-Za-z0-9_%+'-]+)*@(?:[A-Za-z0-9-]+\\.)+[A-Za-z]{2,}");

    private PersonaValidator() {
    }

    static Mono<Persona> validar(Persona persona) {
        if (esTextoInvalido(persona.nombre(), Persona.LONGITUD_MAXIMA_NOMBRE)) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_NOMBRE));
        }
        if (esTextoInvalido(persona.correo(), Persona.LONGITUD_MAXIMA_CORREO)
                || !FORMATO_CORREO.matcher(persona.correo()).matches()) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_CORREO));
        }
        return Mono.just(persona);
    }

    private static boolean esTextoInvalido(String valor, int longitudMaxima) {
        return valor == null || valor.isEmpty() || valor.length() > longitudMaxima;
    }
}
