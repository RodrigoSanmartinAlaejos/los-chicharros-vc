package com.loschicharros.api.me;

import com.loschicharros.api.announcements.dto.AnnouncementResponse;
import com.loschicharros.api.auth.AuthService;
import com.loschicharros.api.auth.SessionCookies;
import com.loschicharros.api.auth.dto.PasswordChangeRequest;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.me.dto.Dependant;
import com.loschicharros.api.me.dto.DependantUpdateRequest;
import com.loschicharros.api.me.dto.MeResponse;
import com.loschicharros.api.me.dto.MeUpdateRequest;
import com.loschicharros.api.me.dto.MyDataExport;
import com.loschicharros.api.me.dto.MyMatch;
import com.loschicharros.api.me.dto.MyTeam;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.users.DeletionRequestService;
import com.loschicharros.api.users.dto.DeletionRequestResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Mi cuenta (contrato OpenAPI, etiqueta «Mi cuenta»): cualquier cuenta con sesión ve y cambia sus
 * datos y su contraseña (H29) y ve sus equipos y sus próximos partidos (H30). El tutor, además, ve
 * y cambia los datos de sus menores (H32). Todos leen sus avisos (H35), descargan sus datos (H36) y
 * piden su borrado (H37).
 */
@Tag(name = "Mi cuenta")
@RestController
@RequestMapping("/api/v1/me")
class MeController {

  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
  private static final String FORBIDDEN = "#/components/responses/Forbidden";
  private static final String EXPORT_FILE = "mis-datos.json";

  private final MeService service;
  private final MyClubService club;
  private final MyAnnouncementsService announcements;
  private final DependantService dependants;
  private final MyDataExportService export;
  private final DeletionRequestService deletionRequests;
  private final AuthService auth;
  private final SessionCookies cookies;

  MeController(
      MeService service,
      MyClubService club,
      MyAnnouncementsService announcements,
      DependantService dependants,
      MyDataExportService export,
      DeletionRequestService deletionRequests,
      AuthService auth,
      SessionCookies cookies) {
    this.service = service;
    this.club = club;
    this.announcements = announcements;
    this.dependants = dependants;
    this.export = export;
    this.deletionRequests = deletionRequests;
    this.auth = auth;
    this.cookies = cookies;
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Mi cuenta y mis datos",
      description = "La cuenta de la sesión, sus roles y los datos de su persona (H27, H29).")
  @ApiResponse(
      responseCode = "200",
      description = "Mi cuenta",
      content = @Content(schema = @Schema(implementation = MeResponse.class)))
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping
  MeResponse get(@AuthenticationPrincipal Jwt jwt) {
    return service.get(userId(jwt));
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Cambiar mis datos",
      description =
          "Cambia el teléfono y el consentimiento de imagen de mi persona. El email solo lo cambia"
              + " el administrador (H29).")
  @ApiResponse(
      responseCode = "200",
      description = "Datos guardados",
      content = @Content(schema = @Schema(implementation = MeResponse.class)))
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @PutMapping
  MeResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MeUpdateRequest request) {
    return service.update(userId(jwt), request);
  }

  // La cookie de esta sesión no llega aquí (es solo para /api/v1/auth): se abre una nueva
  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Cambiar mi contraseña",
      description =
          "Pide la contraseña actual; si no coincide, 400 en `currentPassword`. Cierra las demás"
              + " sesiones abiertas (H29): todas se cierran y la respuesta trae la cookie de una"
              + " sesión nueva para este navegador.")
  @ApiResponse(
      responseCode = "204",
      description = "Contraseña cambiada",
      headers = @Header(name = HttpHeaders.SET_COOKIE, ref = "#/components/headers/RefreshCookie"))
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @PutMapping("/password")
  ResponseEntity<Void> changePassword(
      @AuthenticationPrincipal Jwt jwt,
      @Valid @RequestBody PasswordChangeRequest request,
      HttpServletRequest http) {
    var session = auth.changePassword(userId(jwt), request, http.getRemoteAddr());
    var cookie = cookies.of(session.value(), session.expiresAt());
    return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Mis avisos",
      description =
          "Los avisos al club, a mis equipos o a los de mis menores, y los dirigidos a mí o a mis"
              + " menores; del más reciente al más antiguo (H35).")
  @ApiResponse(responseCode = "200", description = "Mis avisos")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping("/announcements")
  PageResponse<AnnouncementResponse> announcements(
      @AuthenticationPrincipal Jwt jwt, @ParameterObject Pageable pageable) {
    return announcements.mine(userId(jwt), pageable);
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Mis equipos",
      description =
          "Los equipos de la temporada activa donde mi persona, o un menor a mi cargo, tiene una"
              + " pertenencia (H30).")
  @ApiResponse(
      responseCode = "200",
      description = "Mis equipos",
      content = @Content(array = @ArraySchema(schema = @Schema(implementation = MyTeam.class))))
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping("/teams")
  List<MyTeam> teams(@AuthenticationPrincipal Jwt jwt) {
    return club.teams(userId(jwt));
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Mis próximos partidos",
      description =
          "Los partidos programados o aplazados de mis equipos y los de mis menores, desde hoy y"
              + " por fecha (H30).")
  @ApiResponse(
      responseCode = "200",
      description = "Próximos partidos",
      content = @Content(array = @ArraySchema(schema = @Schema(implementation = MyMatch.class))))
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping("/matches")
  List<MyMatch> matches(
      @AuthenticationPrincipal Jwt jwt,
      @Parameter(description = "Cuántos como mucho (de 1 a 50)")
          @RequestParam(defaultValue = "10")
          @Min(1)
          @Max(50)
          int limit) {
    return club.matches(userId(jwt), limit);
  }

  @PreAuthorize(Roles.GUARDIANS)
  @Operation(
      summary = "Mis menores",
      description = "Los menores de los que soy tutor, con sus datos y sus equipos (H32).")
  @ApiResponse(
      responseCode = "200",
      description = "Mis menores",
      content = @Content(array = @ArraySchema(schema = @Schema(implementation = Dependant.class))))
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @GetMapping("/dependants")
  List<Dependant> dependants(@AuthenticationPrincipal Jwt jwt) {
    return dependants.findMine(userId(jwt));
  }

  // Un menor que no es mío da 404 aunque exista: el 403 revelaría que existe (RNF-40)
  @PreAuthorize(Roles.GUARDIANS)
  @Operation(
      summary = "Cambiar los datos de un menor",
      description =
          "Cambia el teléfono de contacto y el consentimiento de imagen de un menor a mi cargo. Si"
              + " no es mío, 404, aunque exista (H32, RNF-40).")
  @ApiResponse(
      responseCode = "200",
      description = "Datos guardados",
      content = @Content(schema = @Schema(implementation = Dependant.class)))
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "403", ref = FORBIDDEN)
  @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
  @PutMapping("/dependants/{id}")
  Dependant updateDependant(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long id,
      @Valid @RequestBody DependantUpdateRequest request) {
    return dependants.update(userId(jwt), id, request);
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Descargar mis datos",
      description =
          "Un JSON con mi persona, mi cuenta (sin contraseña ni tokens), mis pertenencias, mis"
              + " tutelas, mis menores y los avisos dirigidos a mí (H36, RNF-20).")
  @ApiResponse(
      responseCode = "200",
      description = "Mis datos",
      headers =
          @Header(
              name = HttpHeaders.CONTENT_DISPOSITION,
              description = "`attachment; filename=\"mis-datos.json\"`"),
      content = @Content(schema = @Schema(implementation = MyDataExport.class)))
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @GetMapping("/export")
  ResponseEntity<MyDataExport> export(@AuthenticationPrincipal Jwt jwt) {
    var disposition = ContentDisposition.attachment().filename(EXPORT_FILE).build();
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
        .body(export.export(userId(jwt)));
  }

  @PreAuthorize(Roles.AUTHENTICATED)
  @Operation(
      summary = "Pedir el borrado de mis datos",
      description =
          "Crea una petición de borrado con 30 días de plazo. Si ya hay una pendiente, 409 (H37,"
              + " RNF-20).")
  @ApiResponse(
      responseCode = "201",
      description = "Petición creada",
      content = @Content(schema = @Schema(implementation = DeletionRequestResponse.class)))
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
  @PostMapping("/deletion-request")
  ResponseEntity<DeletionRequestResponse> requestDeletion(@AuthenticationPrincipal Jwt jwt) {
    return ResponseEntity.status(HttpStatus.CREATED).body(deletionRequests.request(userId(jwt)));
  }

  /** El id de la cuenta es el {@code sub} del access token (H09). */
  private static long userId(Jwt jwt) {
    return Long.parseLong(jwt.getSubject());
  }
}
