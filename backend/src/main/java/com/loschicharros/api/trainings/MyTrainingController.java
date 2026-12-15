package com.loschicharros.api.trainings;

import com.loschicharros.api.security.Roles;
import com.loschicharros.api.trainings.dto.MyAttendance;
import com.loschicharros.api.trainings.dto.MyTraining;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mis próximos entrenamientos y mi asistencia, y los de mis menores (H51). */
@RestController
@Tag(name = "Mi cuenta")
class MyTrainingController {

  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";

  private final MyTrainingService trainings;

  MyTrainingController(MyTrainingService trainings) {
    this.trainings = trainings;
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Mis próximos entrenamientos",
      description =
          "Los de mis equipos y los de mis menores, desde hoy y por fecha; los cancelados también,"
              + " marcados (H51).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping("/api/v1/me/trainings")
  List<MyTraining> trainings(
      @AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer limit) {
    return trainings.trainings(Long.parseLong(jwt.getSubject()), limit);
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Mi asistencia",
      description =
          "Mi porcentaje de asistencia en cada equipo y el de mis menores; nunca el de otros (H51,"
              + " RNF-49).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping("/api/v1/me/attendance")
  List<MyAttendance> attendance(@AuthenticationPrincipal Jwt jwt) {
    return trainings.attendance(Long.parseLong(jwt.getSubject()));
  }
}
