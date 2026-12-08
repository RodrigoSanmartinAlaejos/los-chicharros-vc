package com.loschicharros.api.auth;

import com.loschicharros.api.auth.dto.AccessTokenResponse;
import com.loschicharros.api.auth.dto.InvitationAcceptRequest;
import com.loschicharros.api.auth.dto.LoginRequest;
import com.loschicharros.api.auth.dto.PasswordResetConfirmRequest;
import com.loschicharros.api.auth.dto.PasswordResetRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Autenticación (contrato OpenAPI, etiqueta «Autenticación»). El access token va en el cuerpo; el
 * refresh token, solo en una cookie {@code HttpOnly}, {@code Secure}, {@code SameSite=Strict} y
 * limitada a {@code /api/v1/auth} (reglas técnicas, regla 2 de autenticación).
 */
@Tag(name = "Autenticación")
@RestController
@RequestMapping(AuthController.PATH)
@EnableConfigurationProperties(SessionProperties.class)
class AuthController {

  static final String PATH = "/api/v1/auth";
  static final String COOKIE = "refresh_token";

  private static final String SET_COOKIE_REF = "#/components/headers/RefreshCookie";
  private static final String BAD_REQUEST = "#/components/responses/BadRequest";
  private static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
  private static final String TOO_MANY_REQUESTS = "#/components/responses/TooManyRequests";

  private final AuthService service;
  private final PasswordResetService passwordReset;
  private final SessionProperties session;

  AuthController(
      AuthService service, PasswordResetService passwordReset, SessionProperties session) {
    this.service = service;
    this.passwordReset = passwordReset;
    this.session = session;
  }

  @Operation(
      summary = "Iniciar sesión",
      description =
          "Devuelve un access token de 15 minutos y pone el refresh token en una cookie"
              + " `HttpOnly`. Tras 5 fallos seguidos para un email desde una IP, esa combinación se"
              + " bloquea 15 minutos; el error es siempre el mismo 401 genérico.")
  @ApiResponse(
      responseCode = "200",
      description = "Sesión iniciada",
      headers = @Header(name = HttpHeaders.SET_COOKIE, ref = SET_COOKIE_REF))
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "429", ref = TOO_MANY_REQUESTS)
  @PostMapping("/login")
  ResponseEntity<AccessTokenResponse> login(
      @Valid @RequestBody LoginRequest request, HttpServletRequest http) {
    return withCookie(service.login(request, http.getRemoteAddr()));
  }

  @Operation(
      summary = "Aceptar una invitación",
      description =
          "Recibe el token del enlace del email y la contraseña nueva, activa la cuenta e inicia la"
              + " sesión (como el login). Un token caducado, usado o que no existe da el mismo 400 en"
              + " `token`, sin decir si la cuenta existe (RNF-38). H23.")
  @ApiResponse(
      responseCode = "200",
      description = "Cuenta activada y sesión iniciada",
      headers = @Header(name = HttpHeaders.SET_COOKIE, ref = SET_COOKIE_REF))
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "429", ref = TOO_MANY_REQUESTS)
  @PostMapping("/invitation/accept")
  ResponseEntity<AccessTokenResponse> acceptInvitation(
      @Valid @RequestBody InvitationAcceptRequest request) {
    return withCookie(service.acceptInvitation(request));
  }

  @Operation(
      summary = "Pedir la recuperación de la contraseña",
      description =
          "Si el email tiene una cuenta activa, le envía un enlace de una hora. La respuesta es"
              + " siempre 202, exista o no la cuenta (RNF-38). H24.")
  @ApiResponse(responseCode = "202", description = "Petición recibida")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "429", ref = TOO_MANY_REQUESTS)
  @PostMapping("/password-reset")
  ResponseEntity<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
    passwordReset.request(request.email());
    return ResponseEntity.accepted().build();
  }

  @Operation(
      summary = "Poner una contraseña nueva",
      description =
          "Recibe el token del enlace y la contraseña nueva. Cierra todas las sesiones abiertas de"
              + " la cuenta. Un token caducado, usado o que no existe da 400 en `token`. H24.")
  @ApiResponse(responseCode = "204", description = "Contraseña cambiada")
  @ApiResponse(responseCode = "400", ref = BAD_REQUEST)
  @ApiResponse(responseCode = "429", ref = TOO_MANY_REQUESTS)
  @PostMapping("/password-reset/confirm")
  ResponseEntity<Void> confirmPasswordReset(
      @Valid @RequestBody PasswordResetConfirmRequest request) {
    passwordReset.confirm(request);
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "Renovar el access token",
      description =
          "Usa el refresh token de la cookie, lo rota y devuelve uno nuevo. Si llega uno ya usado,"
              + " se revocan todas las sesiones del usuario. La sesión termina tras 2 horas sin"
              + " renovar o 7 días después del login.",
      security = @SecurityRequirement(name = "refreshCookie"))
  @ApiResponse(
      responseCode = "200",
      description = "Token renovado",
      headers = @Header(name = HttpHeaders.SET_COOKIE, ref = SET_COOKIE_REF))
  @ApiResponse(responseCode = "401", ref = UNAUTHORIZED)
  @ApiResponse(responseCode = "429", ref = TOO_MANY_REQUESTS)
  @PostMapping("/refresh")
  ResponseEntity<AccessTokenResponse> refresh(
      @CookieValue(name = COOKIE, required = false) String refreshToken) {
    return withCookie(service.refresh(refreshToken));
  }

  @Operation(
      summary = "Cerrar sesión",
      description = "Revoca el refresh token y borra la cookie.",
      security = @SecurityRequirement(name = "refreshCookie"))
  @ApiResponse(responseCode = "204", description = "Sin contenido")
  @ApiResponse(responseCode = "429", ref = TOO_MANY_REQUESTS)
  @PostMapping("/logout")
  ResponseEntity<Void> logout(@CookieValue(name = COOKIE, required = false) String refreshToken) {
    service.logout(refreshToken);
    return ResponseEntity.noContent()
        .header(HttpHeaders.SET_COOKIE, clearedCookie().toString())
        .build();
  }

  /** La sesión no vale: 401 y la cookie se borra, para que el navegador no la vuelva a mandar. */
  @ExceptionHandler(InvalidSessionException.class)
  ResponseEntity<ProblemDetail> handleInvalidSession(
      InvalidSessionException ex, HttpServletRequest request) {
    var problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
    problem.setInstance(URI.create(request.getRequestURI()));
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .header(HttpHeaders.SET_COOKIE, clearedCookie().toString())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  private ResponseEntity<AccessTokenResponse> withCookie(IssuedSession issued) {
    // Redondeado hacia arriba al segundo: el token caduca justo cuando la cookie
    var millis = Duration.between(Instant.now(), issued.refreshExpiresAt()).toMillis();
    var maxAge = Duration.ofSeconds(Math.max(0, (millis + 999) / 1000));
    var cookie = cookie(issued.refreshToken(), maxAge);
    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookie.toString())
        .body(issued.accessToken());
  }

  private ResponseCookie clearedCookie() {
    return cookie("", Duration.ZERO);
  }

  private ResponseCookie cookie(String value, Duration maxAge) {
    return ResponseCookie.from(COOKIE, value)
        .httpOnly(true)
        .secure(session.cookieSecure())
        .sameSite("Strict")
        .path(PATH)
        .maxAge(maxAge)
        .build();
  }
}
