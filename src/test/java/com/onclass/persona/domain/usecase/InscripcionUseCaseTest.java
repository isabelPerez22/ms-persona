package com.onclass.persona.domain.usecase;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.BusinessException;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.domain.model.Bootcamp;
import com.onclass.persona.domain.model.Inscripcion;
import com.onclass.persona.domain.spi.BootcampClientPort;
import com.onclass.persona.domain.spi.InscripcionPersistencePort;
import com.onclass.persona.domain.spi.PersonaPersistencePort;
import com.onclass.persona.domain.spi.ReporteClientPort;
import com.onclass.persona.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscripcionUseCaseTest {

    private static final Long PERSONA_ID = 1L;
    private static final Long NUEVO_ID = 100L;
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    /** En Bogotá todavía es 10 de enero a las 21:30:15; en UTC ya es 11 de enero. */
    private static final Instant AHORA = Instant.parse("2027-01-11T02:30:15.987Z");
    private static final LocalDate HOY = LocalDate.of(2027, 1, 10);
    private static final LocalDateTime FECHA_INSCRIPCION = LocalDateTime.of(2027, 1, 10, 21, 30, 15);
    private static final Bootcamp NUEVO = new Bootcamp(NUEVO_ID, "Nuevo", LocalDate.of(2027, 2, 1), 4);

    @Mock
    private PersonaPersistencePort personaPersistencePort;

    @Mock
    private InscripcionPersistencePort inscripcionPersistencePort;

    @Mock
    private BootcampClientPort bootcampClientPort;

    @Mock
    private TransaccionPort transaccionPort;

    @Mock
    private ReporteClientPort reporteClientPort;

    @Captor
    private ArgumentCaptor<Mono<Long>> cantidadEnviada;

    private InscripcionUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = crearUseCase(BOGOTA);
    }

    @Test
    void inscribir_sinInscripcionesPrevias_guardaConLaFechaDeLaZonaConfiguradaEnSegundos() {
        // Given
        prepararInscripcionExitosa();

        // When / Then
        verificarInscripcionGuardada();
    }

    @Test
    void inscribir_consultaElServicioFueraDeLaTransaccionYBloqueaAntesDeReleer() {
        // Given
        prepararInscripcionExitosa();

        // When
        verificarInscripcionGuardada();

        // Then
        InOrder llamadaYTransaccion = inOrder(bootcampClientPort, transaccionPort);
        llamadaYTransaccion.verify(bootcampClientPort).findAllByIds(Set.of(NUEVO_ID));
        llamadaYTransaccion.verify(transaccionPort).ejecutar(any());
        InOrder orden = inOrder(personaPersistencePort, inscripcionPersistencePort);
        orden.verify(personaPersistencePort).existsById(PERSONA_ID);
        orden.verify(inscripcionPersistencePort).findBootcampIdsByPersonaId(PERSONA_ID);
        orden.verify(personaPersistencePort).existsByIdForUpdate(PERSONA_ID);
        orden.verify(inscripcionPersistencePort).findBootcampIdsByPersonaId(PERSONA_ID);
        orden.verify(inscripcionPersistencePort).save(any());
    }

    @Test
    void inscribir_quintaInscripcionActiva_seGuarda() {
        // Given
        prepararInscripcionExitosa(crearActivos(4));

        // When / Then
        verificarInscripcionGuardada();
    }

    @Test
    void inscribir_sextaInscripcionActiva_fallaSinGuardar() {
        // Given
        Bootcamp[] activos = crearActivos(5);
        prepararPersonaCon(activos);
        simularConsulta(agregar(NUEVO, activos));

        // When / Then
        verificarRechazo(TechnicalMessage.MAX_BOOTCAMPS);
    }

    @Test
    void inscribir_conCincoInscritosYUnoFinalizado_noCuentaElFinalizado() {
        // Given
        Bootcamp finalizado = new Bootcamp(50L, "Finalizado", HOY.minusWeeks(4), 4);
        prepararInscripcionExitosa(agregar(finalizado, crearActivos(4)));

        // When / Then
        verificarInscripcionGuardada();
    }

    @Test
    void inscribir_conInscripcionesABootcampsQueYaNoExisten_noLasCuenta() {
        // Given: cinco inscritos, pero ms-bootcamp solo devuelve cuatro
        Bootcamp[] inscritos = crearActivos(5);
        prepararPersonaCon(inscritos);
        when(bootcampClientPort.findAllByIds(reunirIds(agregar(NUEVO, inscritos))))
                .thenReturn(Mono.just(List.of(agregar(NUEVO, crearActivos(4)))));
        permitirGuardado();

        // When / Then
        verificarInscripcionGuardada();
    }

    @ParameterizedTest(name = "[{index}] cruce {0}")
    @CsvSource({
            "parcial,       2027-02-22, 4",
            "total,         2027-01-25, 10",
            "mismas fechas, 2027-02-01, 4"})
    void inscribir_conCruceDeFechas_fallaIndicandoElBootcampSinGuardar(String caso, LocalDate inicio, int semanas) {
        // Given
        Bootcamp inscrito = new Bootcamp(7L, "Datos", inicio, semanas);
        prepararPersonaCon(inscrito);
        simularConsulta(inscrito, NUEVO);

        // When / Then
        verificarRechazo(TechnicalMessage.FECHAS_CRUZADAS,
                "El bootcamp se cruza en fechas con otro inscrito: Datos (id 7)");
    }

    @Test
    void inscribir_conFechasSeguidas_seGuarda() {
        // Given: uno termina el día que empieza el nuevo y otro empieza el día que el nuevo termina
        prepararInscripcionExitosa(
                new Bootcamp(7L, "Anterior", LocalDate.of(2027, 1, 18), 2),
                new Bootcamp(8L, "Siguiente", LocalDate.of(2027, 3, 1), 2));

        // When / Then
        verificarInscripcionGuardada();
    }

    @Test
    void inscribir_enBootcampYaIniciado_seGuarda() {
        // Given
        prepararPersonaCon();
        simularConsulta(new Bootcamp(NUEVO_ID, "Iniciado", HOY.minusWeeks(1), 4));
        permitirGuardado();

        // When / Then
        verificarInscripcionGuardada();
    }

    @Test
    void inscribir_enBootcampFinalizado_fallaSinGuardar() {
        // Given
        prepararPersonaCon();
        simularConsulta(new Bootcamp(NUEVO_ID, "Finalizado", HOY.minusWeeks(8), 4));

        // When / Then
        verificarRechazo(TechnicalMessage.BOOTCAMP_FINALIZADO);
    }

    @Test
    void inscribir_enBootcampQueFinalizaHoy_fallaSinGuardar() {
        // Given
        prepararPersonaCon();
        simularConsulta(new Bootcamp(NUEVO_ID, "Finaliza hoy", HOY.minusWeeks(4), 4));

        // When / Then
        verificarRechazo(TechnicalMessage.BOOTCAMP_FINALIZADO);
    }

    @Test
    void inscribir_calculaHoyConLaZonaDelReloj() {
        // Given: finaliza el 11 de enero, que en Bogotá es mañana y en UTC es hoy
        prepararPersonaCon();
        simularConsulta(new Bootcamp(NUEVO_ID, "Finaliza el 11", HOY.plusDays(1).minusWeeks(4), 4));
        permitirGuardado();

        // When / Then
        verificarInscripcionGuardada();
        StepVerifier.create(crearUseCase(ZoneOffset.UTC).inscribir(PERSONA_ID, NUEVO_ID))
                .expectErrorSatisfies(error -> verificarBusinessException(error, TechnicalMessage.BOOTCAMP_FINALIZADO,
                        TechnicalMessage.BOOTCAMP_FINALIZADO.getMessage()))
                .verify();
    }

    @Test
    void inscribir_sinBootcampId_fallaSinConsultarNada() {
        // When / Then
        StepVerifier.create(useCase.inscribir(PERSONA_ID, null))
                .expectErrorSatisfies(error -> verificarBusinessException(error, TechnicalMessage.INVALID_BOOTCAMP_ID,
                        TechnicalMessage.INVALID_BOOTCAMP_ID.getMessage()))
                .verify();
        verifyNoInteractions(personaPersistencePort, inscripcionPersistencePort, bootcampClientPort, transaccionPort,
                reporteClientPort);
    }

    @Test
    void inscribir_conPersonaInexistente_fallaSinLlamarAlServicio() {
        // Given
        when(personaPersistencePort.existsById(PERSONA_ID)).thenReturn(Mono.just(false));

        // When / Then
        verificarRechazo(TechnicalMessage.PERSONA_NOT_FOUND);
        verifyNoInteractions(bootcampClientPort);
    }

    @Test
    void inscribir_enUnBootcampYaInscrito_fallaSinLlamarAlServicio() {
        // Given
        prepararPersonaCon(NUEVO);

        // When / Then
        verificarRechazo(TechnicalMessage.PERSONA_YA_INSCRITA);
        verifyNoInteractions(bootcampClientPort);
    }

    @Test
    void inscribir_conBootcampInexistente_fallaSinGuardar() {
        // Given
        prepararPersonaCon();
        when(bootcampClientPort.findAllByIds(Set.of(NUEVO_ID))).thenReturn(Mono.just(List.of()));

        // When / Then
        verificarRechazo(TechnicalMessage.BOOTCAMP_NOT_FOUND);
    }

    @Test
    void inscribir_conElServicioCaido_propagaElErrorSinGuardar() {
        // Given
        prepararPersonaCon();
        when(bootcampClientPort.findAllByIds(Set.of(NUEVO_ID)))
                .thenReturn(Mono.error(new TechnicalException(TechnicalMessage.BOOTCAMP_SERVICE_ERROR)));

        // When / Then
        StepVerifier.create(useCase.inscribir(PERSONA_ID, NUEVO_ID))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.BOOTCAMP_SERVICE_ERROR);
                })
                .verify();
        verificarNadaGuardado();
        verifyNoInteractions(transaccionPort);
    }

    @Test
    void inscribir_cuandoLasInscripcionesCambiaronDuranteLaConsulta_fallaSinGuardar() {
        // Given
        when(personaPersistencePort.existsById(PERSONA_ID)).thenReturn(Mono.just(true));
        when(inscripcionPersistencePort.findBootcampIdsByPersonaId(PERSONA_ID))
                .thenReturn(Mono.just(Set.of()), Mono.just(Set.of(9L)));
        simularConsulta(NUEVO);
        permitirTransaccion();
        when(personaPersistencePort.existsByIdForUpdate(PERSONA_ID)).thenReturn(Mono.just(true));

        // When / Then
        verificarRechazo(TechnicalMessage.INSCRIPCIONES_MODIFICADAS);
    }

    @Test
    void inscribir_cuandoLaPersonaDesapareceAntesDelBloqueo_fallaSinGuardar() {
        // Given
        prepararPersonaCon();
        simularConsulta(NUEVO);
        permitirTransaccion();
        when(personaPersistencePort.existsByIdForUpdate(PERSONA_ID)).thenReturn(Mono.just(false));

        // When / Then
        verificarRechazo(TechnicalMessage.PERSONA_NOT_FOUND);
    }

    @Test
    void inscribir_exitosa_enviaElTotalDeInscritosDelBootcamp() {
        // Given
        prepararInscripcionExitosa();
        when(inscripcionPersistencePort.countByBootcampId(NUEVO_ID)).thenReturn(Mono.just(8L));

        // When
        verificarInscripcionGuardada();

        // Then
        verify(reporteClientPort).enviarCantidadInscritos(eq(NUEVO_ID), cantidadEnviada.capture());
        StepVerifier.create(cantidadEnviada.getValue()).expectNext(8L).verifyComplete();
    }

    @Test
    void inscribir_enviaLaCantidadSoloDespuesDelCommit() {
        // Given
        prepararInscripcionExitosa();
        Sinks.Empty<Void> commit = Sinks.empty();
        when(transaccionPort.ejecutar(any())).thenAnswer(invocacion ->
                invocacion.<Mono<Inscripcion>>getArgument(0).delayUntil(guardada -> commit.asMono()));

        // When / Then
        StepVerifier.create(useCase.inscribir(PERSONA_ID, NUEVO_ID))
                .then(() -> {
                    verify(inscripcionPersistencePort).save(any());
                    verifyNoInteractions(reporteClientPort);
                })
                .then(commit::tryEmitEmpty)
                .expectNextCount(1)
                .verifyComplete();
        verify(reporteClientPort).enviarCantidadInscritos(eq(NUEVO_ID), any());
    }

    @Test
    void inscribir_cuandoFallaElCommit_noEnviaLaCantidad() {
        // Given
        prepararInscripcionExitosa();
        when(transaccionPort.ejecutar(any())).thenAnswer(invocacion ->
                invocacion.<Mono<Inscripcion>>getArgument(0)
                        .then(Mono.error(new TechnicalException(TechnicalMessage.INTERNAL_ERROR))));

        // When / Then
        StepVerifier.create(useCase.inscribir(PERSONA_ID, NUEVO_ID)).verifyError(TechnicalException.class);
        verifyNoInteractions(reporteClientPort);
    }

    private InscripcionUseCase crearUseCase(ZoneId zona) {
        return new InscripcionUseCase(personaPersistencePort, inscripcionPersistencePort, bootcampClientPort,
                transaccionPort, reporteClientPort, Clock.fixed(AHORA, zona));
    }

    private void prepararInscripcionExitosa(Bootcamp... inscritos) {
        prepararPersonaCon(inscritos);
        simularConsulta(agregar(NUEVO, inscritos));
        permitirGuardado();
    }

    private void prepararPersonaCon(Bootcamp... inscritos) {
        when(personaPersistencePort.existsById(PERSONA_ID)).thenReturn(Mono.just(true));
        when(inscripcionPersistencePort.findBootcampIdsByPersonaId(PERSONA_ID))
                .thenReturn(Mono.just(reunirIds(inscritos)));
    }

    private void simularConsulta(Bootcamp... encontrados) {
        when(bootcampClientPort.findAllByIds(reunirIds(encontrados))).thenReturn(Mono.just(List.of(encontrados)));
    }

    private void permitirGuardado() {
        permitirTransaccion();
        when(personaPersistencePort.existsByIdForUpdate(PERSONA_ID)).thenReturn(Mono.just(true));
        when(inscripcionPersistencePort.save(any())).thenAnswer(invocacion -> Mono.just(invocacion.getArgument(0)));
    }

    private void permitirTransaccion() {
        when(transaccionPort.ejecutar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private void verificarInscripcionGuardada() {
        Inscripcion esperada = new Inscripcion(PERSONA_ID, NUEVO_ID, FECHA_INSCRIPCION);
        StepVerifier.create(useCase.inscribir(PERSONA_ID, NUEVO_ID)).expectNext(esperada).verifyComplete();
        verify(inscripcionPersistencePort).save(esperada);
    }

    private void verificarRechazo(TechnicalMessage esperado) {
        verificarRechazo(esperado, esperado.getMessage());
    }

    private void verificarRechazo(TechnicalMessage esperado, String mensaje) {
        StepVerifier.create(useCase.inscribir(PERSONA_ID, NUEVO_ID))
                .expectErrorSatisfies(error -> verificarBusinessException(error, esperado, mensaje))
                .verify();
        verificarNadaGuardado();
    }

    private void verificarNadaGuardado() {
        verify(inscripcionPersistencePort, never()).save(any());
        verifyNoInteractions(reporteClientPort);
    }

    private static void verificarBusinessException(Throwable error, TechnicalMessage esperado, String mensaje) {
        assertThat(error).isInstanceOf(BusinessException.class).hasMessage(mensaje);
        assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(esperado);
    }

    /** Bootcamps de una semana, seguidos, que empiezan mucho después del nuevo. */
    private static Bootcamp[] crearActivos(int cantidad) {
        return LongStream.rangeClosed(1, cantidad)
                .mapToObj(id -> new Bootcamp(id, "Activo " + id, LocalDate.of(2027, 6, 7).plusWeeks(id), 1))
                .toArray(Bootcamp[]::new);
    }

    private static Bootcamp[] agregar(Bootcamp otro, Bootcamp... bootcamps) {
        return Stream.concat(Stream.of(bootcamps), Stream.of(otro)).toArray(Bootcamp[]::new);
    }

    private static Set<Long> reunirIds(Bootcamp... bootcamps) {
        return Stream.of(bootcamps).map(Bootcamp::id).collect(Collectors.toSet());
    }
}
