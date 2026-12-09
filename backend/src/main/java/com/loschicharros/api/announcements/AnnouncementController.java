package com.loschicharros.api.announcements;

import com.loschicharros.api.announcements.dto.AnnouncementRecipient;
import com.loschicharros.api.announcements.dto.AnnouncementRequest;
import com.loschicharros.api.announcements.dto.AnnouncementResponse;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Avisos que se publican (contrato OpenAPI, etiqueta «Avisos», H34). El rol deja pasar; a qué
 * destinatario y qué avisos lo decide {@link AnnouncementService}.
 */
@RestController
@RequestMapping("/api/v1/announcements")
@Tag(name = "Avisos")
class AnnouncementController {

  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
  private static final String FORBIDDEN = "#/components/responses/Forbidden";
  private static final String NOT_FOUND = "#/components/responses/NotFound";

  private final AnnouncementService service;

  AnnouncementController(AnnouncementService service) {
    this.service = service;
  }

  @PreAuthorize(Roles.ANNOUNCERS)
  @Operation(
      summary = "Listar los avisos que gestiono",
      description =
          "El coordinador y el administrador ven todos; el resto de roles que publican, los que"
              + " han escrito ellos. Del más reciente al más antiguo (H34).")
  @ApiResponse(responseCode = "200", description = "Avisos")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @GetMapping
  PageResponse<AnnouncementResponse> search(
      @RequestParam(required = false) Audience audience,
      @RequestParam(required = false) Long teamId,
      @ParameterObject Pageable pageable) {
    return service.search(audience, teamId, pageable);
  }

  @PreAuthorize(Roles.ANNOUNCERS)
  @Operation(
      summary = "Publicar un aviso",
      description =
          "Quién puede a qué destinatario, según la matriz: club (coordinador, comunicación,"
              + " administrador), equipo (entrenador de ese equipo, coordinador, administrador) y"
              + " persona (entrenador de un equipo de esa persona, coordinador, tesorero,"
              + " administrador). Si no puede, 403 (H34).")
  @ApiResponse(responseCode = "201", description = "Aviso publicado")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @PostMapping
  ResponseEntity<AnnouncementResponse> publish(@Valid @RequestBody AnnouncementRequest request) {
    var created = service.publish(request);
    var location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @PreAuthorize(Roles.ANNOUNCERS)
  @Operation(
      summary = "Borrar un aviso",
      description = "Su autor, el coordinador o el administrador; el resto recibe 403 (H34).")
  @ApiResponse(responseCode = "204", description = "Aviso borrado")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = NOT_FOUND)
  @DeleteMapping("/{id}")
  ResponseEntity<Void> delete(@PathVariable Long id) {
    service.delete(id);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize(Roles.PERSON_ANNOUNCERS)
  @Operation(
      summary = "Buscar a quién mandar un aviso",
      description =
          "Personas sin borrar por nombre, con solo el id y el nombre completo; como mucho 20. Al"
              + " entrenador, solo las de los equipos que entrena (H34).")
  @ApiResponse(responseCode = "200", description = "Personas")
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @GetMapping("/recipients")
  List<AnnouncementRecipient> recipients(@RequestParam(required = false) String search) {
    return service.recipients(search);
  }
}
