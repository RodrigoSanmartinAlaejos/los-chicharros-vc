package com.loschicharros.api.users;

import com.loschicharros.api.security.Roles;
import com.loschicharros.api.users.dto.DeletionRequestResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Peticiones de borrado de datos desde el panel (contrato OpenAPI, etiqueta «Usuarios»; H37). Solo
 * del administrador (matriz de permisos: «Atender una petición de exportación o borrado de datos»).
 */
@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/v1/admin/deletion-requests")
class DeletionRequestController {

  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
  private static final String FORBIDDEN = "#/components/responses/Forbidden";

  private final DeletionRequestService service;

  DeletionRequestController(DeletionRequestService service) {
    this.service = service;
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(
      summary = "Listar peticiones de borrado",
      description =
          "Por defecto, las pendientes, de la que vence antes a la que vence después (H37).")
  @ApiResponse(
      responseCode = "200",
      description = "Peticiones",
      content =
          @Content(
              array =
                  @ArraySchema(schema = @Schema(implementation = DeletionRequestResponse.class))))
  @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @GetMapping
  List<DeletionRequestResponse> list(
      @Parameter(
              description = "`pending` (las pendientes) o `all` (también las atendidas)",
              schema =
                  @Schema(
                      allowableValues = {"pending", "all"},
                      defaultValue = "pending"))
          @RequestParam(defaultValue = "pending")
          @Pattern(regexp = "pending|all", message = "Tiene que ser pending o all")
          String status) {
    return service.list("all".equals(status));
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(
      summary = "Atender una petición de borrado",
      description =
          "Anonimiza la persona de la cuenta, desactiva la cuenta y borra sus roles, tokens y"
              + " sesiones; partidos y clasificaciones se quedan. Si ya estaba atendida, 409"
              + " (H37).")
  @ApiResponse(
      responseCode = "200",
      description = "Petición atendida",
      content = @Content(schema = @Schema(implementation = DeletionRequestResponse.class)))
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
  @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
  @PostMapping("/{id}/complete")
  DeletionRequestResponse complete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
    return service.complete(id, Long.parseLong(jwt.getSubject()));
  }
}
