package com.onclass.persona.infrastructure.adapters.webclient.adapter;

import com.onclass.persona.domain.enums.TechnicalMessage;
import com.onclass.persona.domain.exception.TechnicalException;
import com.onclass.persona.infrastructure.adapters.webclient.config.ReporteClientProperties;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** El envío ocurre en segundo plano: cada test espera el log final para saber que terminó. */
@ExtendWith(OutputCaptureExtension.class)
class ReporteClientAdapterTest {

    private static final Long BOOTCAMP_ID = 10L;
    private static final Mono<Long> CANTIDAD = Mono.just(8L);
    private static final String LOG_ENVIADO = "Cantidad de inscritos enviada del bootcamp con id 10";
    private static final String LOG_FALLIDO = "No se pudo enviar la cantidad de inscritos del bootcamp con id 10";
    private static final String LOG_REINTENTOS_AGOTADOS = "Retries exhausted: 3/3";
    private static final int REINTENTOS = 3;
    private static final Duration ESPERA_INICIAL = Duration.ofMillis(10);
    private static final Duration TIMEOUT_HOLGADO = Duration.ofSeconds(10);
    private static final Duration TIMEOUT_CORTO = Duration.ofMillis(500);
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
    void enviarCantidadInscritos_conRespuesta200_enviaUnSoloPutConElTotal(CapturedOutput output) throws Exception {
        // Given
        encolarRespuestas(200);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarCantidadInscritos(BOOTCAMP_ID, CANTIDAD);

        // Then
        esperarLog(output, LOG_ENVIADO);
        RecordedRequest peticion = servidor.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("PUT");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/reportes/bootcamps/10/inscritos");
        JSONAssert.assertEquals("{\"cantidadPersonas\": 8}", peticion.getBody().utf8(), true);
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void enviarCantidadInscritos_conUnaRespuesta500_reintentaHastaEnviarla(CapturedOutput output) {
        // Given
        encolarRespuestas(500, 200);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarCantidadInscritos(BOOTCAMP_ID, CANTIDAD);

        // Then
        esperarLog(output, LOG_ENVIADO);
        assertThat(servidor.getRequestCount()).isEqualTo(2);
        assertThat(output).doesNotContain(LOG_FALLIDO);
    }

    @Test
    void enviarCantidadInscritos_conRespuestas500_agotaLosReintentosYRegistraElErrorConElId(CapturedOutput output) {
        // Given
        encolarRespuestas(500, 500, 500, 500);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarCantidadInscritos(BOOTCAMP_ID, CANTIDAD);

        // Then
        esperarLog(output, LOG_FALLIDO);
        assertThat(servidor.getRequestCount()).isEqualTo(1 + REINTENTOS);
    }

    @Test
    void enviarCantidadInscritos_conRespuesta400_registraElErrorSinReintentar(CapturedOutput output) {
        // Given
        encolarRespuestas(400);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarCantidadInscritos(BOOTCAMP_ID, CANTIDAD);

        // Then
        esperarLog(output, LOG_FALLIDO);
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void enviarCantidadInscritos_cuandoLaRespuestaSuperaElTimeout_reintentaHastaEnviarla(CapturedOutput output) {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(200)
                .headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());
        encolarRespuestas(200);

        // When
        crearAdapter(TIMEOUT_CORTO).enviarCantidadInscritos(BOOTCAMP_ID, CANTIDAD);

        // Then
        esperarLog(output, LOG_ENVIADO);
        assertThat(servidor.getRequestCount()).isEqualTo(2);
    }

    @Test
    void enviarCantidadInscritos_conConexionRechazada_reintentaYRegistraElError(CapturedOutput output) {
        // Given
        ReporteClientAdapter adapter = crearAdapter(TIMEOUT_HOLGADO);
        servidor.close();

        // When
        adapter.enviarCantidadInscritos(BOOTCAMP_ID, CANTIDAD);

        // Then
        esperarLog(output, LOG_REINTENTOS_AGOTADOS);
        assertThat(output).contains(LOG_FALLIDO);
    }

    @Test
    void enviarCantidadInscritos_cuandoFallaElConteo_registraElErrorSinLlamarAlServicio(CapturedOutput output) {
        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarCantidadInscritos(BOOTCAMP_ID,
                Mono.error(new TechnicalException(TechnicalMessage.INTERNAL_ERROR)));

        // Then
        esperarLog(output, LOG_FALLIDO);
        assertThat(servidor.getRequestCount()).isZero();
    }

    private ReporteClientAdapter crearAdapter(Duration timeout) {
        String url = "http://" + servidor.getHostName() + ":" + servidor.getPort();
        return new ReporteClientAdapter(WebClient.create(url),
                new ReporteClientProperties(url, timeout, REINTENTOS, ESPERA_INICIAL));
    }

    private void encolarRespuestas(int... estados) {
        for (int estado : estados) {
            servidor.enqueue(new MockResponse.Builder().code(estado).build());
        }
    }

    private static void esperarLog(CapturedOutput output, String mensaje) {
        await().untilAsserted(() -> assertThat(output).contains(mensaje));
    }
}
