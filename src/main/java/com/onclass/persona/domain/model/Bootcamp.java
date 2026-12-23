package com.onclass.persona.domain.model;

import java.time.LocalDate;

/** Bootcamp administrado por ms-bootcamp, con los datos necesarios para validar una inscripción. */
public record Bootcamp(Long id, String nombre, LocalDate fechaLanzamiento, int duracionSemanas) {

    /** Primer día en que el bootcamp ya no se dicta. */
    public LocalDate fechaFin() {
        return fechaLanzamiento.plusWeeks(duracionSemanas);
    }

    public boolean estaFinalizado(LocalDate hoy) {
        return !fechaFin().isAfter(hoy);
    }

    public boolean seCruzaCon(Bootcamp otro) {
        return fechaLanzamiento.isBefore(otro.fechaFin()) && otro.fechaLanzamiento.isBefore(fechaFin());
    }
}
