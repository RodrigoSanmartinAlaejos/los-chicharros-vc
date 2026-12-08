package com.loschicharros.api.users;

import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.users.dto.UserCreateRequest;
import com.loschicharros.api.users.dto.UserPatchRequest;
import com.loschicharros.api.users.dto.UserResponse;
import com.loschicharros.api.users.dto.UserRolesRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * Cuentas del club (contrato OpenAPI, etiqueta «Usuarios»). Todo es solo del administrador (matriz
 * de permisos: «Crear, desactivar e invitar usuarios» y «Asignar y quitar roles»).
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
  @Operation(
      summary = "Listar cuentas",
      description = "Busca por nombre o email, sin distinguir mayúsculas ni tildes (H26).")
  @GetMapping
  PageResponse<UserResponse> list(
      @Parameter(description = "Parte del nombre, los apellidos o el email")
          @RequestParam(required = false)
          @Size(max = 100)
          String search,
      @Parameter(description = "Solo las cuentas con este rol") @RequestParam(required = false)
          Role role,
      @ParameterObject Pageable pageable) {
    return service.search(search, role, pageable);
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(summary = "Obtener una cuenta")
  @GetMapping("/{id}")
  UserResponse findById(@PathVariable Long id) {
    return service.findById(id);
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(
      summary = "Activar, desactivar o cambiar el email",
      description =
          "Desactivar revoca sus sesiones. Dejar el club sin ningún administrador activo da 409;"
              + " un email que ya usa otra cuenta, también (H26).")
  @PatchMapping("/{id}")
  UserResponse update(@PathVariable Long id, @Valid @RequestBody UserPatchRequest request) {
    return service.update(id, request);
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(
      summary = "Sustituir los roles de una cuenta",
      description =
          "Sustituye todos los roles menos `GUARDIAN`, que depende de las tutelas (enviarlo da"
              + " 400). Quitar el último `ADMIN` activo da 409. Los cambios valen desde el"
              + " siguiente access token (H26).")
  @PutMapping("/{id}/roles")
  UserResponse replaceRoles(@PathVariable Long id, @Valid @RequestBody UserRolesRequest request) {
    return service.replaceRoles(id, request);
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
