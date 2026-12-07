package com.loschicharros.api.users;

import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.users.dto.UserCreateRequest;
import com.loschicharros.api.users.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Cuentas del club (contrato OpenAPI, etiqueta «Usuarios»). Todo es solo del administrador (matriz
 * de permisos: «Crear, desactivar e invitar usuarios»).
 */
@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/v1/admin/users")
class UserAdminController {

  private final UserAdminService service;

  UserAdminController(UserAdminService service) {
    this.service = service;
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(summary = "Listar cuentas", description = "Por email (H22; H26 añade la búsqueda).")
  @GetMapping
  PageResponse<UserResponse> list(@ParameterObject Pageable pageable) {
    return service.list(pageable);
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(
      summary = "Crear una cuenta e invitar",
      description =
          "Crea la cuenta sin contraseña para una persona adulta y le envía la invitación (7"
              + " días). Persona menor o rol `GUARDIAN` a mano, 400; email o persona que ya tienen"
              + " cuenta, 409 (H22).")
  @PostMapping
  ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
    var created = service.create(request);
    var location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .replaceQuery(null)
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  // Reenviar no crea nada: 204, no el 201 de la convención para POST
  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(
      summary = "Reenviar la invitación",
      description =
          "Anula la invitación anterior y envía una nueva de 7 días. Si la cuenta ya tiene"
              + " contraseña, 409 (H22).")
  @ApiResponse(responseCode = "204", description = "Invitación enviada")
  @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
  @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
  @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
  @PostMapping("/{id}/invitation")
  ResponseEntity<Void> resendInvitation(@PathVariable Long id) {
    service.resendInvitation(id);
    return ResponseEntity.noContent().build();
  }
}
