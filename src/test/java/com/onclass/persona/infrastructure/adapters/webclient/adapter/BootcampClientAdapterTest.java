package com.onclass.persona.infrastructure.adapters.webclient.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.domain.model.Bootcamp;
import com.onclass.persona.infrastructure.adapters.webclient.config.BootcampClientProperties;
import com.onclass.persona.infrastructure.adapters.webclient.mapper.BootcampClientMapper;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class BootcampClientAdapterTest {

    private static final Set<Long> IDS = Set.of(3L, 1L, 2L);
    private static final Duration TIMEOUT_HOLGADO = Duration.ofSeconds(10);
    private static final Duration TIMEOUT_CORTO = Duration.ofMillis(200);
    private static final long DEMORA_RESPUESTA_SEGUNDOS = 2;

    private MockWebServer servidor;

    @BeforeEach
    void setUp() throws IOException {
        servidor = new MockWebServer();
        servidor.start();
    }

    @AfterEach
    void tearDown() {
        servidor.close();
    }

    @Test
    void findAllByIds_conRespuesta200_retornaLosBootcampsEnUnaSolaPeticion() throws InterruptedException {
        // Given
        servidor.enqueue(crearRespuestaJson("""
                [{"id": 1, "nombre": "Backend", "fechaLanzamiento": "2027-02-01", "duracionSemanas": 12},
                 {"id": 3, "nombre": "Datos", "fechaLanzamiento": "2027-06-01", "duracionSemanas": 4}]
                """).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS))
                .expectNext(List.of(
                        new Bootcamp(1L, "Backend", LocalDate.of(2027, 2, 1), 12),
                        new Bootcamp(3L, "Datos", LocalDate.of(2027, 6, 1), 4)))
                .verifyComplete();
        RecordedRequest peticion = servidor.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("GET");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/bootcamps/detalle");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo("1,2,3");
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void findAllByIds_sinCoincidencias_retornaListaVacia() {
        // Given
        servidor.enqueue(crearRespuestaJson("[]").build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS)).expectNext(List.of()).verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404, 500, 503})
    void findAllByIds_conRespuestaDeError_fallaConErrorDelServicio(int status) {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(status).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO));
    }

    @Test
    void findAllByIds_conCuerpoIlegible_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(crearRespuestaJson("no es json").build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO));
    }

    @Test
    void findAllByIds_cuandoLaRespuestaSuperaElTimeout_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(crearRespuestaJson("[]").headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_CORTO));
    }

    @Test
    void findAllByIds_conConexionRechazada_fallaConErrorDelServicio() {
        // Given
        BootcampClientAdapter adapter = crearAdapter(TIMEOUT_HOLGADO);
        servidor.close();

        // When / Then
        verificarErrorDelServicio(adapter);
    }

    private BootcampClientAdapter crearAdapter(Duration timeout) {
        String url = "http://" + servidor.getHostName() + ":" + servidor.getPort();
        return new BootcampClientAdapter(
                WebClient.create(url), new BootcampClientProperties(url, timeout), new BootcampClientMapper());
    }

    private static void verificarErrorDelServicio(BootcampClientAdapter adapter) {
        StepVerifier.create(adapter.findAllByIds(IDS))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.BOOTCAMP_SERVICE_ERROR);
                })
                .verify();
    }

    private static MockResponse.Builder crearRespuestaJson(String cuerpo) {
        return new MockResponse.Builder()
                .code(200)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(cuerpo);
    }
}
