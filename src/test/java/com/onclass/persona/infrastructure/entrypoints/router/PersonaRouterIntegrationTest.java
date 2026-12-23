package com.onclass.persona.infrastructure.entrypoints.router;

import com.onclass.persona.TestcontainersConfiguration;
import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.model.Bootcamp;
import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaBootcampEntity;
import com.onclass.persona.infrastructure.adapters.persistence.entity.PersonaEntity;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import mockwebserver3.SocketEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.onclass.persona.infrastructure.entrypoints.router.PersonaRouter.INSCRIPCIONES_PATH;
import static com.onclass.persona.infrastructure.entrypoints.router.PersonaRouter.PERSONAS_PATH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Contexto completo con MySQL en Testcontainers y ms-bootcamp y ms-reporte simulados, con las tablas limpias en cada test. */
@SpringBootTest
@Import({TestcontainersConfiguration.class, PersonaRouterIntegrationTest.RelojFijo.class})
@ExtendWith(OutputCaptureExtension.class)
class PersonaRouterIntegrationTest {

    private static final String NOMBRE = "Ana Gómez";
    private static final String CORREO = "ana.gomez@example.com";
    /** En UTC ya es 11 de enero, pero en la zona configurada (Bogotá) todavía es 10 de enero. */
    private static final Instant AHORA = Instant.parse("2027-01-11T02:30:00Z");
    private static final LocalDate HOY = LocalDate.of(2027, 1, 10);
    private static final String FECHA_INSCRIPCION = "2027-01-10T21:30:00";
    private static final Bootcamp BACKEND = new Bootcamp(1L, "Backend", LocalDate.of(2027, 2, 1), 4);
    private static final Bootcamp CRUZADO = new Bootcamp(2L, "Datos", LocalDate.of(2027, 2, 15), 4);
    private static final long ID_INEXISTENTE = 999_999_999L;
    /** Corta para que los reintentos a ms-reporte terminen pronto. */
    private static final String ESPERA_INICIAL_REPORTE = "10ms";
    private static final long ESPERA_MAXIMA_SEGUNDOS = 5;

    private static final Map<Long, Bootcamp> CATALOGO = new ConcurrentHashMap<>();
    private static MockWebServer servidorBootcamps;
    private static MockWebServer servidorReportes;

    @Autowired
    private R2dbcEntityTemplate entityTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    private WebTestClient webTestClient;
    private int peticionesPrevias;

    // Sin cierre explícito: el contexto de Spring queda en caché apuntando a estos servidores
    @DynamicPropertySource
    static void configurarServiciosExternos(DynamicPropertyRegistry registry) throws IOException {
        if (servidorBootcamps == null) {
            servidorBootcamps = new MockWebServer();
            servidorBootcamps.start();
            servidorReportes = new MockWebServer();
            servidorReportes.start();
        }
        registry.add("services.bootcamp.url",
                () -> "http://" + servidorBootcamps.getHostName() + ":" + servidorBootcamps.getPort());
        registry.add("services.reporte.url",
                () -> "http://" + servidorReportes.getHostName() + ":" + servidorReportes.getPort());
        registry.add("services.reporte.espera-inicial", () -> ESPERA_INICIAL_REPORTE);
    }

    @BeforeEach
    void prepararEscenario() {
        webTestClient = WebTestClient.bindToApplicationContext(applicationContext).build();
        peticionesPrevias = servidorBootcamps.getRequestCount();
        CATALOGO.clear();
        responderCon(PersonaRouterIntegrationTest::responderDesdeCatalogo);
        responderReportesCon(peticion -> new MockResponse.Builder().code(200).build());
        StepVerifier.create(entityTemplate.delete(PersonaBootcampEntity.class).all()
                        .then(entityTemplate.delete(PersonaEntity.class).all()))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void registrarPersona_conDatosValidos_responde201SinRegistrarElCorreoEnElLog(CapturedOutput output) {
        registrar(NOMBRE, CORREO)
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.nombre").isEqualTo(NOMBRE)
                .jsonPath("$.correo").isEqualTo(CORREO);
        assertThat(output.getAll()).contains("Persona registrada con id").doesNotContain(CORREO);
    }

    @Test
    void registrarPersona_conCorreoRepetido_responde409SinRegistrarElCorreoEnElLog(CapturedOutput output) {
        // Given
        crearPersona();

        // When / Then
        verificarError(registrar("Otra persona", CORREO), TechnicalMessage.PERSONA_ALREADY_EXISTS);
        assertThat(output.getAll()).doesNotContain(CORREO);
    }

    @Test
    void registrarPersona_conDatosInvalidos_responde400() {
        verificarError(registrar("", CORREO), TechnicalMessage.INVALID_NOMBRE);
        verificarError(registrar(NOMBRE, "correo-invalido"), TechnicalMessage.INVALID_CORREO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "{\"nombre\": {}, \"correo\": \"" + CORREO + "\"}"})
    void registrarPersona_conCuerpoIlegible_responde400SinRegistrarElCorreoEnElLog(String cuerpo, CapturedOutput output) {
        verificarError(enviar(PERSONAS_PATH, cuerpo), TechnicalMessage.INVALID_REQUEST);
        assertThat(output.getAll()).doesNotContain(CORREO);
    }

    @Test
    void inscribir_conBootcampDisponible_responde201YGuardaLaFechaEnLaZonaConfigurada() {
        // Given
        publicar(BACKEND);
        Long personaId = crearPersona();

        // When / Then
        inscribir(personaId, BACKEND.id())
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(3)
                .jsonPath("$.personaId").isEqualTo(personaId)
                .jsonPath("$.bootcampId").isEqualTo(BACKEND.id())
                .jsonPath("$.fechaInscripcion").isEqualTo(FECHA_INSCRIPCION);
        assertThat(buscarInscripciones()).containsExactly(
                new PersonaBootcampEntity(personaId, BACKEND.id(), LocalDateTime.parse(FECHA_INSCRIPCION)));
    }

    @Test
    void inscribir_consultaElNuevoYLosInscritosEnUnaSolaLlamada() {
        // Given
        Bootcamp siguiente = new Bootcamp(3L, "Siguiente", BACKEND.fechaFin(), 4);
        publicar(BACKEND, siguiente);
        Long personaId = crearPersona();
        inscribir(personaId, BACKEND.id()).expectStatus().isCreated();

        // When
        inscribir(personaId, siguiente.id()).expectStatus().isCreated();

        // Then
        assertThat(contarPeticiones()).isEqualTo(2);
        assertThat(buscarInscripciones()).hasSize(2);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{}                       | INVALID_BOOTCAMP_ID",
            "{\"bootcampId\": null}   | INVALID_BOOTCAMP_ID",
            "{\"bootcampId\": \"x\"}  | INVALID_REQUEST",
            "{\"bootcampId\": 1.5}    | INVALID_REQUEST",
            "{                        | INVALID_REQUEST"})
    void inscribir_conCuerpoInvalido_responde400(String cuerpo, TechnicalMessage esperado) {
        verificarError(enviar(INSCRIPCIONES_PATH, cuerpo, crearPersona()), esperado);
        verificarSinInscripciones();
    }

    @Test
    void inscribir_conPersonaIdNoNumerico_responde400() {
        verificarError(inscribir("abc", BACKEND.id()), TechnicalMessage.INVALID_PERSONA_ID);
    }

    @Test
    void inscribir_conPersonaInexistente_responde404SinLlamarAMsBootcamp() {
        verificarError(inscribir(ID_INEXISTENTE, BACKEND.id()), TechnicalMessage.PERSONA_NOT_FOUND);
        assertThat(contarPeticiones()).isZero();
    }

    @Test
    void inscribir_conBootcampInexistente_responde404() {
        verificarError(inscribir(crearPersona(), ID_INEXISTENTE), TechnicalMessage.BOOTCAMP_NOT_FOUND);
        verificarSinInscripciones();
    }

    @Test
    void inscribir_dosVecesEnElMismoBootcamp_responde409SinVolverALlamarAMsBootcamp() {
        // Given
        publicar(BACKEND);
        Long personaId = crearPersona();
        inscribir(personaId, BACKEND.id()).expectStatus().isCreated();

        // When / Then
        verificarError(inscribir(personaId, BACKEND.id()), TechnicalMessage.PERSONA_YA_INSCRITA);
        assertThat(contarPeticiones()).isEqualTo(1);
        assertThat(buscarInscripciones()).hasSize(1);
    }

    @Test
    void inscribir_conCruceDeFechas_responde409IndicandoElBootcamp() {
        // Given
        publicar(BACKEND, CRUZADO);
        Long personaId = crearPersona();
        inscribir(personaId, BACKEND.id()).expectStatus().isCreated();

        // When / Then
        verificarError(inscribir(personaId, CRUZADO.id()), TechnicalMessage.FECHAS_CRUZADAS,
                TechnicalMessage.FECHAS_CRUZADAS.getMessage() + ": Backend (id 1)");
        assertThat(buscarInscripciones()).hasSize(1);
    }

    @Test
    void inscribir_enSeisBootcampsSeguidos_aceptaCincoYRechazaElSextoCon409() {
        // Given
        Long personaId = crearPersona();
        for (long id = 1; id <= 6; id++) {
            publicar(new Bootcamp(id, "Bootcamp " + id, HOY.plusWeeks(id), 1));
        }

        // When / Then
        for (long id = 1; id <= 5; id++) {
            inscribir(personaId, id).expectStatus().isCreated();
        }
        verificarError(inscribir(personaId, 6L), TechnicalMessage.MAX_BOOTCAMPS);
        assertThat(buscarInscripciones()).hasSize(5);
    }

    @Test
    void inscribir_enBootcampIniciado_responde201() {
        // Given
        publicar(new Bootcamp(1L, "Iniciado", HOY.minusWeeks(1), 4));

        // When / Then
        inscribir(crearPersona(), 1L).expectStatus().isCreated();
    }

    @ParameterizedTest(name = "[{index}] finalizó hace {0} días")
    @ValueSource(ints = {0, 30})
    void inscribir_enBootcampFinalizado_responde409(int dias) {
        // Given
        publicar(new Bootcamp(1L, "Finalizado", HOY.minusWeeks(4).minusDays(dias), 4));

        // When / Then
        verificarError(inscribir(crearPersona(), 1L), TechnicalMessage.BOOTCAMP_FINALIZADO);
        verificarSinInscripciones();
    }

    @Test
    void inscribir_enBootcampQueFinalizaManianaEnLaZonaConfigurada_responde201() {
        // Given: en UTC ya sería el día en que finaliza
        publicar(new Bootcamp(1L, "Finaliza mañana", HOY.plusDays(1).minusWeeks(4), 4));

        // When / Then
        inscribir(crearPersona(), 1L).expectStatus().isCreated();
    }

    @Test
    void inscribir_conMsBootcampCaido_responde503() {
        // Given
        responderCon(peticion -> new MockResponse.Builder().code(500).build());

        // When / Then
        verificarError(inscribir(crearPersona(), BACKEND.id()), TechnicalMessage.BOOTCAMP_SERVICE_ERROR);
        verificarSinInscripciones();
    }

    @Test
    void inscribir_dosSimultaneasQueSeCruzan_guardaSoloUna() {
        // Given: ms-bootcamp responde cuando ambas ya leyeron las inscripciones, así las dos validan sin ver a la otra
        publicar(BACKEND, CRUZADO);
        Long personaId = crearPersona();
        CyclicBarrier ambasConsultaron = new CyclicBarrier(2);
        responderCon(peticion -> {
            ambasConsultaron.await(2, TimeUnit.SECONDS);
            return responderDesdeCatalogo(peticion);
        });

        // When
        List<CompletableFuture<Integer>> peticiones = Stream.of(BACKEND, CRUZADO)
                .map(bootcamp -> CompletableFuture.supplyAsync(() -> inscribir(personaId, bootcamp.id())
                        .returnResult(Void.class).getStatus().value()))
                .toList();
        List<Integer> estados = peticiones.stream().map(CompletableFuture::join).toList();

        // Then
        assertThat(estados).containsExactlyInAnyOrder(201, 409);
        assertThat(buscarInscripciones()).hasSize(1);
    }

    @Test
    void inscribir_enviaAMsReporteElTotalDeInscritosDelBootcamp() throws Exception {
        // Given: un id propio, porque ms-reporte simulado es compartido y recibe envíos de otros tests
        Bootcamp bootcamp = new Bootcamp(801L, "Total", BACKEND.fechaLanzamiento(), 4);
        Bootcamp otro = new Bootcamp(802L, "Otro", bootcamp.fechaFin(), 4);
        publicar(bootcamp, otro);
        Long primera = crearPersona();
        Long segunda = crearPersona("luis.perez@example.com");
        inscribir(primera, otro.id()).expectStatus().isCreated();

        // When / Then
        inscribir(primera, bootcamp.id()).expectStatus().isCreated();
        verificarCantidadEnviada(bootcamp.id(), 1);
        inscribir(segunda, bootcamp.id()).expectStatus().isCreated();
        verificarCantidadEnviada(bootcamp.id(), 2);
    }

    @Test
    void inscribir_conMsReporteLento_responde201SinEsperarlo() throws Exception {
        // Given: ms-reporte no responde hasta que el test lo libere
        Bootcamp bootcamp = new Bootcamp(803L, "Lento", BACKEND.fechaLanzamiento(), 4);
        publicar(bootcamp);
        CountDownLatch liberarReportes = new CountDownLatch(1);
        responderReportesCon(peticion -> {
            liberarReportes.await();
            return new MockResponse.Builder().code(200).build();
        });

        try {
            // When / Then: el 201 llega con ms-reporte todavía retenido
            inscribir(crearPersona(), bootcamp.id()).expectStatus().isCreated();
            liberarReportes.countDown();
            verificarCantidadEnviada(bootcamp.id(), 1);
        } finally {
            liberarReportes.countDown();
        }
    }

    @Test
    void inscribir_conMsReporteCaido_responde201YConservaLaInscripcion(CapturedOutput output) {
        // Given
        Bootcamp bootcamp = new Bootcamp(804L, "Sin reporte", BACKEND.fechaLanzamiento(), 4);
        publicar(bootcamp);
        Long personaId = crearPersona();
        responderReportesCon(peticion -> new MockResponse.Builder()
                .onResponseStart(new SocketEffect.CloseSocket()).build());

        // When
        inscribir(personaId, bootcamp.id()).expectStatus().isCreated();

        // Then
        await().untilAsserted(() -> assertThat(output)
                .contains("No se pudo enviar la cantidad de inscritos del bootcamp con id " + bootcamp.id()));
        assertThat(output.getAll()).doesNotContain(CORREO, NOMBRE);
        assertThat(buscarInscripciones()).containsExactly(
                new PersonaBootcampEntity(personaId, bootcamp.id(), LocalDateTime.parse(FECHA_INSCRIPCION)));
    }

    @Test
    void apiDocs_documentaAmbasRutasConSusErrores() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + PERSONAS_PATH + "'].post.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("201", "400", "409", "500"))
                .jsonPath("$.paths['" + INSCRIPCIONES_PATH + "'].post.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString())
                        .contains("201", "400", "404", "409", "500", "503"))
                .jsonPath("$.paths['" + INSCRIPCIONES_PATH + "'].post.responses['409'].description")
                .value(descripcion -> assertThat(descripcion.toString()).contains(
                        TechnicalMessage.PERSONA_YA_INSCRITA.getCode(),
                        TechnicalMessage.MAX_BOOTCAMPS.getCode(),
                        TechnicalMessage.FECHAS_CRUZADAS.getCode(),
                        TechnicalMessage.INSCRIPCIONES_MODIFICADAS.getCode(),
                        TechnicalMessage.BOOTCAMP_FINALIZADO.getCode()));
    }

    private WebTestClient.ResponseSpec registrar(String nombre, String correo) {
        return enviar(PERSONAS_PATH, """
                {"nombre": "%s", "correo": "%s"}
                """.formatted(nombre, correo));
    }

    private WebTestClient.ResponseSpec inscribir(Object personaId, Long bootcampId) {
        return enviar(INSCRIPCIONES_PATH, """
                {"bootcampId": %d}
                """.formatted(bootcampId), personaId);
    }

    private WebTestClient.ResponseSpec enviar(String ruta, String cuerpo, Object... variables) {
        return webTestClient.post().uri(ruta, variables)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(cuerpo)
                .exchange();
    }

    private Long crearPersona() {
        return crearPersona(CORREO);
    }

    private Long crearPersona(String correo) {
        List<Long> idGenerado = new ArrayList<>();
        StepVerifier.create(entityTemplate.insert(new PersonaEntity(null, NOMBRE, correo)))
                .consumeNextWith(persona -> idGenerado.add(persona.id()))
                .verifyComplete();
        return idGenerado.get(0);
    }

    private List<PersonaBootcampEntity> buscarInscripciones() {
        List<PersonaBootcampEntity> inscripciones = new ArrayList<>();
        StepVerifier.create(entityTemplate.select(PersonaBootcampEntity.class).all().collectList())
                .consumeNextWith(inscripciones::addAll)
                .verifyComplete();
        return inscripciones;
    }

    private void verificarSinInscripciones() {
        assertThat(buscarInscripciones()).isEmpty();
    }

    private int contarPeticiones() {
        return servidorBootcamps.getRequestCount() - peticionesPrevias;
    }

    private static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado) {
        verificarError(respuesta, esperado, esperado.getMessage());
    }

    private static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado, String mensaje) {
        respuesta.expectStatus().isEqualTo(esperado.getHttpStatus())
                .expectBody()
                .jsonPath("$.code").isEqualTo(esperado.getCode())
                .jsonPath("$.message").isEqualTo(mensaje)
                .jsonPath("$.timestamp").exists();
    }

    /** Omite los envíos de bootcamps de otros tests. */
    private static void verificarCantidadEnviada(Long bootcampId, int esperada) throws Exception {
        String ruta = "/api/reportes/bootcamps/" + bootcampId + "/inscritos";
        RecordedRequest peticion;
        do {
            peticion = servidorReportes.takeRequest(ESPERA_MAXIMA_SEGUNDOS, TimeUnit.SECONDS);
            assertThat(peticion).as("envío a " + ruta).isNotNull();
        } while (!peticion.getUrl().encodedPath().equals(ruta));
        assertThat(peticion.getMethod()).isEqualTo("PUT");
        JSONAssert.assertEquals("{\"cantidadPersonas\": %d}".formatted(esperada), peticion.getBody().utf8(), true);
    }

    private static void publicar(Bootcamp... bootcamps) {
        Stream.of(bootcamps).forEach(bootcamp -> CATALOGO.put(bootcamp.id(), bootcamp));
    }

    private static void responderCon(Respuesta respuesta) {
        servidorBootcamps.setDispatcher(crearDispatcher(respuesta));
    }

    private static void responderReportesCon(Respuesta respuesta) {
        servidorReportes.setDispatcher(crearDispatcher(respuesta));
    }

    private static Dispatcher crearDispatcher(Respuesta respuesta) {
        return new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest peticion) {
                try {
                    return respuesta.crear(peticion);
                } catch (Exception error) {
                    return new MockResponse.Builder().code(500).build();
                }
            }
        };
    }

    /** Igual que ms-bootcamp: devuelve solo los ids solicitados que existen. */
    private static MockResponse responderDesdeCatalogo(RecordedRequest peticion) {
        String cuerpo = Stream.of(peticion.getUrl().queryParameter("ids").split(","))
                .map(id -> CATALOGO.get(Long.valueOf(id)))
                .filter(Objects::nonNull)
                .map(bootcamp -> """
                        {"id": %d, "nombre": "%s", "fechaLanzamiento": "%s", "duracionSemanas": %d}
                        """.formatted(bootcamp.id(), bootcamp.nombre(), bootcamp.fechaLanzamiento(),
                        bootcamp.duracionSemanas()))
                .collect(Collectors.joining(",", "[", "]"));
        return new MockResponse.Builder()
                .code(200)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(cuerpo)
                .build();
    }

    @FunctionalInterface
    private interface Respuesta {
        MockResponse crear(RecordedRequest peticion) throws Exception;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RelojFijo {

        @Bean
        @Primary
        Clock relojFijo(@Value("${app.zona-horaria}") ZoneId zonaHoraria) {
            return Clock.fixed(AHORA, zonaHoraria);
        }
    }
}
