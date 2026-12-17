package com.loschicharros.api.matches;

import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.matches.dto.ForfeitRequest;
import com.loschicharros.api.matches.dto.MatchPatchRequest;
import com.loschicharros.api.matches.dto.MatchRequest;
import com.loschicharros.api.matches.dto.MatchResponse;
import com.loschicharros.api.matches.dto.MatchResultRequest;
import com.loschicharros.api.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Partidos (contrato OpenAPI, etiqueta «Partidos»). Leer es público: es el calendario de la web.
 * Escribir es del coordinador y del administrador; el resultado, también del entrenador de uno de
 * los dos equipos (matriz de permisos, H38).
 */
@Tag(name = "Partidos")
@RestController
@RequestMapping("/api/v1/matches")
class MatchController {

  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
  private static final String FORBIDDEN = "#/components/responses/Forbidden";
  private static final String NOT_FOUND = "#/components/responses/NotFound";

  private final MatchService matches;

  MatchController(MatchService matches) {
    this.matches = matches;
  }

  @Operation(summary = "Listar partidos")
  @GetMapping
  PageResponse<MatchResponse> search(
      @RequestParam(required = false) Long teamId,
      @RequestParam(required = false) Long venueId,
      @Parameter(description = "Desde (incluido), ISO 8601")
          @RequestParam(required = false)
          @DateTimeFormat(iso = ISO.DATE)
          LocalDate from,
      @Parameter(description = "Hasta (incluido), ISO 8601")
          @RequestParam(required = false)
          @DateTimeFormat(iso = ISO.DATE)
          LocalDate to,
      @Parameter(description = "Uno o varios estados (`status=FINISHED&status=FORFEITED`)")
          @RequestParam(name = "status", required = false)
          List<MatchStatus> statuses,
      @Parameter(
              description = "true: solo partidos con un equipo del club; false: solo sin ninguno")
          @RequestParam(required = false)
          Boolean ownClub,
      @ParameterObject Pageable pageable) {
    return matches.search(teamId, venueId, from, to, statuses, ownClub, pageable);
  }

  @Operation(summary = "Obtener un partido")
  @GetMapping("/{id}")
  MatchResponse findById(@PathVariable Long id) {
    return matches.findById(id);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(summary = "Crear un partido")
  @PostMapping
  ResponseEntity<MatchResponse> create(@Valid @RequestBody MatchRequest request) {
    var created = matches.create(request);
    var location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(summary = "Sustituir un partido")
  @PutMapping("/{id}")
  MatchResponse update(@PathVariable Long id, @Valid @RequestBody MatchRequest request) {
    return matches.update(id, request);
  }

  // PATCH no sigue la tabla de la convención: cambiar el estado nunca da 409
  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(
      summary = "Cambiar el estado de un partido",
      description =
          "Aplazar (`POSTPONED`), cancelar (`CANCELLED`) o volver a programar (`SCHEDULED`). Si el"
              + " partido tenía resultado, lo pierde, se recalcula la clasificación y queda en el"
              + " historial (RNF-45).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @PatchMapping("/{id}")
  MatchResponse change(@PathVariable Long id, @Valid @RequestBody MatchPatchRequest request) {
    return matches.change(id, request);
  }

  // El entrenador pasa el @PreAuthorize; el servicio comprueba que entrena a uno de los equipos
  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Registrar o corregir el resultado",
      description =
          "Primera vez: el entrenador de uno de los equipos (solo partidos ya empezados), el"
              + " coordinador o el administrador; corregir un resultado finalizado o una"
              + " incomparecencia, solo el coordinador y el administrador (H40; al entrenador,"
              + " 403). Recalcula la clasificación y anota el historial en la misma transacción"
              + " (RNF-45). Un set imposible da 400 en `sets[n]`. 409 si el partido está aplazado"
              + " o cancelado.")
  @PutMapping("/{id}/result")
  MatchResponse enterResult(@PathVariable Long id, @Valid @RequestBody MatchResultRequest request) {
    return matches.enterResult(id, request);
  }

  // Acción sobre el partido, no un alta: 200 con el partido, no 201
  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(
      summary = "Registrar una incomparecencia",
      description =
          "El partido queda `FORFEITED`, 3-0 y 25-0 en cada set para el otro equipo, y la"
              + " clasificación resta la sanción de la competición al que no se presentó (H41)."
              + " Sustituye el resultado que hubiera. 409 si el partido está aplazado o"
              + " cancelado.")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
  @PostMapping("/{id}/forfeit")
  MatchResponse forfeit(@PathVariable Long id, @Valid @RequestBody ForfeitRequest request) {
    return matches.forfeit(id, request);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(
      summary = "Borrar un partido",
      description = "409 si tiene registros que dependen de él.")
  @DeleteMapping("/{id}")
  ResponseEntity<Void> delete(@PathVariable Long id) {
    matches.delete(id);
    return ResponseEntity.noContent().build();
  }
}
