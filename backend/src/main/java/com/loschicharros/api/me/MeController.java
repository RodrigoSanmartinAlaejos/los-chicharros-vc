package com.loschicharros.api.me;

import com.loschicharros.api.auth.AuthService;
import com.loschicharros.api.auth.SessionCookies;
import com.loschicharros.api.auth.dto.PasswordChangeRequest;
import com.loschicharros.api.me.dto.MeResponse;
import com.loschicharros.api.me.dto.MeUpdateRequest;
import com.loschicharros.api.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Mi cuenta (contrato OpenAPI, etiqueta «Mi cuenta»): cualquier cuenta con sesión ve y cambia sus
 * datos y su contraseña (matriz de permisos: «Ver y editar su perfil y cambiar su contraseña»).
 */
@Tag(name = "Mi cuenta")
@RestController
@RequestMapping("/api/v1/me")
class MeController {

  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";

  private final MeService service;
  private final AuthService auth;
  private final SessionCookies cookies;

  MeController(MeService service, AuthService auth, SessionCookies cookies) {
    this.service = service;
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

  /** El id de la cuenta es el {@code sub} del access token (H09). */
  private static long userId(Jwt jwt) {
    return Long.parseLong(jwt.getSubject());
  }
}
