package com.loschicharros.api.trainings;

import com.loschicharros.api.security.Roles;
import com.loschicharros.api.trainings.dto.AttendanceEntryRequest;
import com.loschicharros.api.trainings.dto.AttendanceSheet;
import com.loschicharros.api.trainings.dto.TeamStats;
import com.loschicharros.api.trainings.dto.TrainingScheduleRequest;
import com.loschicharros.api.trainings.dto.TrainingScheduleResponse;
import com.loschicharros.api.trainings.dto.TrainingSessionPatchRequest;
import com.loschicharros.api.trainings.dto.TrainingSessionRequest;
import com.loschicharros.api.trainings.dto.TrainingSessionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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

/**
 * Horario semanal y entrenamientos de un equipo (contrato OpenAPI, etiqueta «Entrenamientos»; H47).
 * Los gestiona el entrenador del equipo, la coordinación o la administración (matriz de permisos):
 * el {@code @PreAuthorize} deja pasar al entrenador y el servicio comprueba que es su equipo.
 */
@Tag(name = "Entrenamientos")
@RestController
@RequestMapping("/api/v1")
class TrainingController {

  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
  private static final String FORBIDDEN = "#/components/responses/Forbidden";
  private static final String NOT_FOUND = "#/components/responses/NotFound";
  private static final String CONFLICT = "#/components/responses/Conflict";

  private final TrainingService trainings;
  private final AttendanceService attendance;

  TrainingController(TrainingService trainings, AttendanceService attendance) {
    this.trainings = trainings;
    this.attendance = attendance;
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(summary = "Horario semanal de un equipo")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @GetMapping("/teams/{id}/training-schedules")
  List<TrainingScheduleResponse> schedule(@PathVariable Long id) {
    return trainings.schedule(id);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Añadir una franja al horario",
      description =
          "Genera las sesiones de esa franja desde hoy hasta el final de la temporada (H47).")
  @ApiResponse(responseCode = "201", description = "Creado")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @PostMapping("/teams/{id}/training-schedules")
  ResponseEntity<TrainingScheduleResponse> add(
      @PathVariable Long id, @Valid @RequestBody TrainingScheduleRequest request) {
    var created = trainings.add(id, request);
    return ResponseEntity.created(URI.create("/api/v1/training-schedules/" + created.id()))
        .body(created);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Cambiar una franja del horario",
      description =
          "Rehace las sesiones futuras de la franja que no tienen lista pasada; las pasadas no"
              + " cambian (H47).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @PutMapping("/training-schedules/{id}")
  TrainingScheduleResponse change(
      @PathVariable Long id, @Valid @RequestBody TrainingScheduleRequest request) {
    return trainings.change(id, request);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Quitar una franja del horario",
      description =
          "Borra sus sesiones futuras sin lista pasada; las demás se quedan como sueltas (H47).")
  @ApiResponse(responseCode = "204", description = "Sin contenido")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @DeleteMapping("/training-schedules/{id}")
  ResponseEntity<Void> remove(@PathVariable Long id) {
    trainings.remove(id);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Entrenamientos de un equipo",
      description = "Por fecha; sin `from`, desde hoy (H47, H48, H49).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @GetMapping("/teams/{id}/trainings")
  List<TrainingSessionResponse> trainings(
      @PathVariable Long id,
      @Parameter(description = "Desde (incluido), día de Canarias")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate from,
      @Parameter(description = "Hasta (incluido), día de Canarias")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate to) {
    return trainings.trainings(id, from, to);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(summary = "Añadir un entrenamiento suelto", description = "Fuera del horario (H48).")
  @ApiResponse(responseCode = "201", description = "Creado")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @PostMapping("/teams/{id}/trainings")
  ResponseEntity<TrainingSessionResponse> addLoose(
      @PathVariable Long id, @Valid @RequestBody TrainingSessionRequest request) {
    var created = trainings.addLoose(id, request);
    return ResponseEntity.created(URI.create("/api/v1/trainings/" + created.id())).body(created);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Mover o cancelar un entrenamiento",
      description =
          "Un entrenamiento cancelado no cuenta para la asistencia; uno con lista pasada no se"
              + " puede mover (409) (H48).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @ApiResponse(responseCode = "409", ref = CONFLICT)
  @PatchMapping("/trainings/{id}")
  TrainingSessionResponse change(
      @PathVariable Long id, @Valid @RequestBody TrainingSessionPatchRequest request) {
    return trainings.change(id, request);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Lista de un entrenamiento",
      description =
          "Los jugadores de la plantilla con su asistencia, o sin marcar si aún no se ha pasado"
              + " (H49).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @GetMapping("/trainings/{id}/attendance")
  AttendanceSheet attendance(@PathVariable Long id) {
    return attendance.sheet(id);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Pasar lista",
      description =
          "Sustituye la lista entera. Solo desde el día del entrenamiento y si no está cancelado"
              + " (409); cada persona tiene que ser jugador de la plantilla (400) (H49).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @ApiResponse(responseCode = "409", ref = CONFLICT)
  @PutMapping("/trainings/{id}/attendance")
  AttendanceSheet takeAttendance(
      @PathVariable Long id, @RequestBody List<AttendanceEntryRequest> request) {
    return attendance.take(id, request);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS_AND_COACHES)
  @Operation(
      summary = "Estadísticas de asistencia de un equipo",
      description =
          "Porcentaje de cada jugador y del equipo, y sus convocatorias aceptadas (H50, RNF-49).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @GetMapping("/teams/{id}/stats")
  TeamStats stats(@PathVariable Long id) {
    return attendance.teamStats(id);
  }
}
