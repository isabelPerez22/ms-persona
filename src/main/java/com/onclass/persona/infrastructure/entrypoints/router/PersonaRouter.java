package com.onclass.persona.infrastructure.entrypoints.router;

import com.onclass.persona.domain.model.Inscripcion;
import com.onclass.persona.infrastructure.entrypoints.dto.ErrorResponse;
import com.onclass.persona.infrastructure.entrypoints.dto.InscripcionRequest;
import com.onclass.persona.infrastructure.entrypoints.dto.InscripcionResponse;
import com.onclass.persona.infrastructure.entrypoints.dto.PersonaRequest;
import com.onclass.persona.infrastructure.entrypoints.dto.PersonaResponse;
import com.onclass.persona.infrastructure.entrypoints.handler.InscripcionHandler;
import com.onclass.persona.infrastructure.entrypoints.handler.PersonaHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * Rutas funcionales del microservicio. Cada ruta necesita su @RouterOperation para aparecer en Swagger.
 */
@Configuration
public class PersonaRouter {

    public static final String PERSONAS_PATH = "/api/personas";
    public static final String INSCRIPCIONES_PATH =
            PERSONAS_PATH + "/{" + InscripcionHandler.VARIABLE_PERSONA_ID + "}/inscripciones";
    private static final String TAG_PERSONAS = "Personas";

    @Bean
    @RouterOperations({
            @RouterOperation(
                    path = PERSONAS_PATH,
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = PersonaHandler.class,
                    beanMethod = "registrarPersona",
                    operation = @Operation(
                            operationId = "registrarPersona",
                            summary = "Registrar una persona",
                            description = "Registra una persona con nombre y correo. El correo es único.",
                            tags = {TAG_PERSONAS},
                            requestBody = @RequestBody(
                                    required = true,
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = PersonaRequest.class))),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "Persona registrada",
                                            content = @Content(schema = @Schema(implementation = PersonaResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Solicitud, nombre o correo inválido",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "409", description = "Ya existe una persona con ese correo",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            })),
            @RouterOperation(
                    path = INSCRIPCIONES_PATH,
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = InscripcionHandler.class,
                    beanMethod = "inscribir",
                    operation = @Operation(
                            operationId = "inscribirPersona",
                            summary = "Inscribir una persona en un bootcamp",
                            description = "Una persona puede tener máximo " + Inscripcion.MAXIMO_BOOTCAMPS_ACTIVOS
                                    + " bootcamps no finalizados, sin cruce de fechas entre sus inscripciones. "
                                    + "Se permite un bootcamp ya iniciado, pero no uno finalizado.",
                            tags = {TAG_PERSONAS},
                            parameters = @Parameter(
                                    name = InscripcionHandler.VARIABLE_PERSONA_ID,
                                    in = ParameterIn.PATH,
                                    required = true,
                                    description = "Id de la persona",
                                    example = "1",
                                    schema = @Schema(type = "integer", format = "int64")),
                            requestBody = @RequestBody(
                                    required = true,
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = InscripcionRequest.class))),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "Persona inscrita",
                                            content = @Content(schema = @Schema(implementation = InscripcionResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Solicitud o id inválido",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "404", description = "La persona o el bootcamp no existe",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "409",
                                            description = "La inscripción no se permite. Según el código: "
                                                    + "PER-409-2, ya está inscrita; "
                                                    + "PER-409-3, alcanzó el máximo de bootcamps; "
                                                    + "PER-409-4, cruce de fechas (el mensaje indica con cuál bootcamp); "
                                                    + "PER-409-5, sus inscripciones cambiaron durante la solicitud y debe reintentar; "
                                                    + "PER-409-6, el bootcamp ya finalizó",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503", description = "ms-bootcamp no responde",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            }))
    })
    public RouterFunction<ServerResponse> personaRoutes(PersonaHandler personaHandler,
                                                        InscripcionHandler inscripcionHandler) {
        return RouterFunctions.route()
                .POST(PERSONAS_PATH, personaHandler::registrarPersona)
                .POST(INSCRIPCIONES_PATH, inscripcionHandler::inscribir)
                .build();
    }
}
