package com.loschicharros.api.callups;

import com.loschicharros.api.callups.dto.CallUpCandidate;
import com.loschicharros.api.callups.dto.CallUpSetRequest;
import com.loschicharros.api.callups.dto.CallUpSheet;
import com.loschicharros.api.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Convocatorias de un partido (contrato OpenAPI, etiqueta «Convocatorias»; H44). Las hace el
 * entrenador de uno de los equipos del club del partido, la coordinación o la administración
 * (matriz de permisos): el {@code @PreAuthorize} deja pasar al entrenador y el servicio comprueba
 * que es su equipo.
 */
@Tag(name = "Convocatorias")
@RestController
@RequestMapping("/api/v1/matches/{id}/call-ups")
class CallUpController {

  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
  private static final String FORBIDDEN = "#/components/responses/Forbidden";
  private static final String NOT_FOUND = "#/components/responses/NotFound";

  private final CallUpService callUps;

  CallUpController(CallUpService callUps) {
    this.callUps = callUps;
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Ver la convocatoria de un partido",
      description =
          "Con las respuestas, los comentarios y el contacto de cada convocado (H44, H46).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @GetMapping
  CallUpSheet sheet(@PathVariable Long id) {
    return callUps.sheet(id);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Convocar o cambiar la convocatoria",
      description =
          "Sustituye la lista de convocados y la fecha límite. Los que siguen conservan su"
              + " respuesta; los que se quitan pierden la suya. Solo partidos sin empezar de un"
              + " equipo del club (H44); 409 si ya empezó o está aplazado o cancelado.")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
  @PutMapping
  CallUpSheet set(@PathVariable Long id, @Valid @RequestBody CallUpSetRequest request) {
    return callUps.set(id, request);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Jugadores que se pueden convocar",
      description =
          "Los de la plantilla del equipo y los de otros equipos del club de la temporada, por"
              + " nombre; como mucho 20 si se busca (H44).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @GetMapping("/candidates")
  List<CallUpCandidate> candidates(
      @PathVariable Long id,
      @Parameter(description = "Equipo del club que convoca") @RequestParam(required = false)
          Long teamId,
      @Parameter(
              description =
                  "Parte del nombre o de los apellidos, sin distinguir mayúsculas" + " ni tildes")
          @RequestParam(required = false)
          @Size(max = 100)
          String search) {
    return callUps.candidates(id, teamId, search);
  }
}
