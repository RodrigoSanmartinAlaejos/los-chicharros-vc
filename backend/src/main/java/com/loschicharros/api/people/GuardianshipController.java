package com.loschicharros.api.people;

import com.loschicharros.api.people.dto.GuardianshipRequest;
import com.loschicharros.api.people.dto.GuardianshipResponse;
import com.loschicharros.api.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Tutores de un menor (contrato OpenAPI, etiqueta «Personas»; H31), de la coordinación y del
 * administrador, como el resto de Personas.
 */
@Tag(name = "Personas")
@RestController
@RequestMapping("/api/v1/people/{id}/guardians")
class GuardianshipController {

  private final GuardianshipService service;

  GuardianshipController(GuardianshipService service) {
    this.service = service;
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(summary = "Tutores de un menor")
  @GetMapping
  List<GuardianshipResponse> findAll(@PathVariable Long id) {
    return service.findOfMinor(id);
  }

  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(
      summary = "Registrar un tutor",
      description =
          "El tutor tiene que ser adulto y la persona de la ruta, menor (400). La misma tutela dos"
              + " veces, 409. Si el tutor tiene cuenta, gana el rol `GUARDIAN`.")
  @PostMapping
  ResponseEntity<GuardianshipResponse> add(
      @PathVariable Long id, @Valid @RequestBody GuardianshipRequest request) {
    var created = service.add(id, request);
    var location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{guardianshipId}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  // Quitar una tutela no choca con nada: 204 o 404, nunca 409
  @PreAuthorize(Roles.SPORTS_MANAGERS)
  @Operation(
      summary = "Quitar un tutor",
      description = "Si era la última tutela del tutor, su cuenta pierde el rol `GUARDIAN`.")
  @ApiResponse(responseCode = "204", description = "Tutela quitada")
  @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
  @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
  @DeleteMapping("/{guardianshipId}")
  ResponseEntity<Void> remove(@PathVariable Long id, @PathVariable Long guardianshipId) {
    service.remove(id, guardianshipId);
    return ResponseEntity.noContent().build();
  }
}
