package com.loschicharros.api.callups;

import com.loschicharros.api.callups.dto.CallUpAnswerRequest;
import com.loschicharros.api.callups.dto.MyCallUp;
import com.loschicharros.api.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Mis convocatorias (H45): las veo y respondo, yo o, si es de un menor a mi cargo, como su tutor.
 * Cualquier cuenta puede llamar; lo que no es suyo da 404.
 */
@RestController
class MyCallUpController {

  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";

  private final MyCallUpService callUps;

  MyCallUpController(MyCallUpService callUps) {
    this.callUps = callUps;
  }

  @Tag(name = "Mi cuenta")
  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Mis convocatorias",
      description = "Las mías y las de mis menores, de la más próxima a la más lejana (H45, H51).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping("/api/v1/me/call-ups")
  List<MyCallUp> mine(
      @AuthenticationPrincipal Jwt jwt,
      @Parameter(
              description =
                  "`pending`: sin responder y con plazo; `upcoming`: de partidos que no se han"
                      + " jugado; `all`: también las pasadas")
          @RequestParam(defaultValue = "upcoming")
          String status) {
    return callUps.mine(Long.parseLong(jwt.getSubject()), status);
  }

  @Tag(name = "Convocatorias")
  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Responder a una convocatoria",
      description =
          "El convocado o, si es menor, uno de sus tutores; lo ajeno da 404. Se puede cambiar"
              + " hasta la fecha límite; después, 409 con la fecha (H45).")
  @ApiResponse(responseCode = "200", description = "OK")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
  @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
  @PutMapping("/api/v1/call-ups/{id}")
  MyCallUp answer(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long id,
      @Valid @RequestBody CallUpAnswerRequest request) {
    return callUps.answer(Long.parseLong(jwt.getSubject()), id, request);
  }
}
