package com.onclass.persona.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BootcampTest {

    /** Del 1 al 28 de febrero: la fecha fin es el 1 de marzo. */
    private static final Bootcamp BOOTCAMP = new Bootcamp(1L, "Backend", LocalDate.of(2027, 2, 1), 4);

    @Test
    void fechaFin_sumaLasSemanasALaFechaDeLanzamiento() {
        assertThat(BOOTCAMP.fechaFin()).isEqualTo(LocalDate.of(2027, 3, 1));
    }

    @ParameterizedTest(name = "[{index}] hoy {0} -> finalizado {1}")
    @CsvSource({
            "2027-01-31, false",
            "2027-02-01, false",
            "2027-02-28, false",
            "2027-03-01, true",
            "2027-03-02, true"})
    void estaFinalizado_desdeElDiaDeLaFechaFin(LocalDate hoy, boolean esperado) {
        assertThat(BOOTCAMP.estaFinalizado(hoy)).isEqualTo(esperado);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource({
            "mismas fechas,            2027-02-01, 4, true",
            "parcial al inicio,        2027-01-18, 4, true",
            "parcial al final,         2027-02-22, 4, true",
            "contenido,                2027-02-08, 1, true",
            "lo contiene,              2027-01-04, 20, true",
            "empieza cuando termina,   2027-03-01, 4, false",
            "termina cuando empieza,   2027-01-04, 4, false",
            "separados,                2027-06-01, 4, false"})
    void seCruzaCon_evaluaElCruceEnAmbosSentidos(String caso, LocalDate lanzamiento, int semanas, boolean esperado) {
        // Given
        Bootcamp otro = new Bootcamp(2L, "Datos", lanzamiento, semanas);

        // When / Then
        assertThat(BOOTCAMP.seCruzaCon(otro)).isEqualTo(esperado);
        assertThat(otro.seCruzaCon(BOOTCAMP)).isEqualTo(esperado);
    }
}
