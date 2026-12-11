package com.loschicharros.api.auth;

import com.loschicharros.api.auth.dto.AccessTokenResponse;
import com.loschicharros.api.auth.dto.InvitationAcceptRequest;
import com.loschicharros.api.auth.dto.LoginRequest;
import com.loschicharros.api.auth.dto.PasswordChangeRequest;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.UnauthorizedException;
import com.loschicharros.api.security.TokenService;
import com.loschicharros.api.users.AccountTokenService;
import com.loschicharros.api.users.AccountTokenType;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inicio, renovación y cierre de la sesión, aceptar una invitación (H23) y cambiar la contraseña
 * desde el perfil (H29).
 */
@Service
public class AuthService {

  /** El mismo mensaje para cualquier enlace que no sirve, sin decir por qué (RNF-38). */
  static final String INVALID_INVITATION =
      "El enlace no sirve: ha caducado o ya se usó. Pide una invitación nueva al club";

  /** Contraseña actual equivocada o bloqueada en el perfil (H29). */
  static final String WRONG_CURRENT_PASSWORD = "La contraseña actual no es correcta";

  private static final Logger log = LoggerFactory.getLogger(AuthService.class);

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final TokenService tokens;
  private final RefreshTokenService refreshTokens;
  private final LoginAttempts attempts;
  private final AccountTokenService accountTokens;
  private final FailedLoginAlert failedLoginAlert;

  /**
   * Hash con el que se compara cuando el email no existe, para que la respuesta tarde lo mismo y no
   * delate qué emails hay.
   */
  private final String dummyHash;

  public AuthService(
      UserRepository users,
      PasswordEncoder passwordEncoder,
      TokenService tokens,
      RefreshTokenService refreshTokens,
      LoginAttempts attempts,
      AccountTokenService accountTokens,
      FailedLoginAlert failedLoginAlert) {
    this.users = users;
    this.passwordEncoder = passwordEncoder;
    this.tokens = tokens;
    this.refreshTokens = refreshTokens;
    this.attempts = attempts;
    this.accountTokens = accountTokens;
    this.failedLoginAlert = failedLoginAlert;
    this.dummyHash = passwordEncoder.encode("contraseña-que-nunca-coincide");
  }

  /**
   * Comprueba las credenciales y abre una sesión: access token y refresh token. Tras 5 fallos
   * seguidos para un email desde una IP, esa combinación se bloquea 15 minutos ({@link
   * LoginAttempts}) y la respuesta es la misma aunque la contraseña sea buena.
   *
   * @param ip IP del cliente, para el bloqueo por intentos fallidos
   * @throws InvalidCredentialsException si el email no existe, la contraseña no coincide, la cuenta
   *     no puede entrar o el email está bloqueado desde esa IP; siempre la misma
   */
  @Transactional
  public IssuedSession login(LoginRequest request, String ip) {
    var email = User.normalizeEmail(request.email());
    var user = users.findByEmail(email);
    // Sin contraseña (invitación pendiente) también se compara con el hash ficticio
    var hash = user.map(User::getPasswordHash).orElse(dummyHash);
    // Se compara siempre, también si está bloqueado, para que la respuesta tarde lo mismo
    var matches = passwordEncoder.matches(request.password(), hash);
    if (attempts.isBlocked(email, ip)) {
      log.warn("Login rechazado: demasiados intentos fallidos desde {}", ip);
      throw new InvalidCredentialsException();
    }
    if (user.isEmpty() || !matches || !user.get().canLogIn()) {
      if (attempts.recordFailure(email, ip)) {
        // Solo se avisa a una cuenta que puede entrar: sin cuenta o pendiente, no hay a quién
        user.filter(User::canLogIn).ifPresent(failedLoginAlert::send);
      }
      log.info("Login fallido");
      throw new InvalidCredentialsException();
    }
    attempts.recordSuccess(email, ip);
    log.info("Login correcto del usuario {}", user.get().getId());
    return startSession(user.get());
  }

  /**
   * Acepta una invitación: guarda la contraseña, marca el enlace como usado y abre la sesión como
   * el login (H23).
   *
   * @throws InvalidFieldException en {@code token} si el enlace no existe, caducó, ya se usó o se
   *     anuló, o si la cuenta está desactivada, borrada o ya tiene contraseña; siempre el mismo
   *     mensaje
   */
  @Transactional
  public IssuedSession acceptInvitation(InvitationAcceptRequest request) {
    var user =
        accountTokens
            .consume(request.token(), AccountTokenType.INVITATION)
            .filter(User::isInvitationPending)
            .orElseThrow(() -> new InvalidFieldException("token", INVALID_INVITATION));
    user.changePassword(passwordEncoder.encode(request.password()));
    log.info("Invitación aceptada por el usuario {}", user.getId());
    return startSession(user);
  }

  /**
   * Renueva la sesión: rota el refresh token y emite un access token nuevo.
   *
   * @throws InvalidSessionException si el refresh token no vale o la cuenta ya no puede entrar
   */
  @Transactional(noRollbackFor = InvalidSessionException.class)
  public IssuedSession refresh(String rawRefreshToken) {
    var rotation = refreshTokens.rotate(rawRefreshToken);
    var user = users.findById(rotation.userId()).filter(User::canLogIn);
    if (user.isEmpty()) {
      refreshTokens.endAllSessions(rotation.userId());
      throw new InvalidSessionException();
    }
    var refresh = rotation.token();
    return new IssuedSession(accessTokenFor(user.get()), refresh.value(), refresh.expiresAt());
  }

  /**
   * Cierra la sesión del refresh token, si lo hay. El access token caduca solo en 15 minutos como
   * mucho; el frontend lo borra de memoria.
   */
  public void logout(String rawRefreshToken) {
    refreshTokens.endSession(rawRefreshToken);
  }

  /**
   * Cambia la contraseña de la cuenta de la sesión (H29). Una actual equivocada cuenta como un
   * fallo de login ({@link LoginAttempts}), para que el perfil no sirva para probar contraseñas;
   * con el email bloqueado desde esa IP, se rechaza aunque sea buena. Si la cambia, cierra todas
   * sus sesiones y abre una nueva para este navegador.
   *
   * @param userId cuenta de la sesión
   * @param request contraseña actual y nueva
   * @param ip IP del cliente, para el bloqueo por intentos fallidos
   * @return el refresh token de la sesión nueva, para la cookie
   * @throws UnauthorizedException si la cuenta ya no puede entrar
   * @throws InvalidFieldException en {@code currentPassword} si no coincide o está bloqueada, y en
   *     {@code newPassword} si es igual que la actual
   */
  @Transactional
  public RefreshTokenService.NewRefreshToken changePassword(
      long userId, PasswordChangeRequest request, String ip) {
    var user =
        users
            .findById(userId)
            .filter(User::canLogIn)
            .orElseThrow(() -> new UnauthorizedException("Tu sesión ya no es válida"));
    var email = user.getEmail();
    var matches = passwordEncoder.matches(request.currentPassword(), user.getPasswordHash());
    if (attempts.isBlocked(email, ip) || !matches) {
      if (!matches && attempts.recordFailure(email, ip)) {
        failedLoginAlert.send(user);
      }
      throw new InvalidFieldException("currentPassword", WRONG_CURRENT_PASSWORD);
    }
    if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
      throw new InvalidFieldException("newPassword", "La contraseña nueva es igual que la actual");
    }
    attempts.recordSuccess(email, ip);
    user.changePassword(passwordEncoder.encode(request.newPassword()));
    log.info("Contraseña cambiada por el usuario {}", userId);
    return refreshTokens.replaceAllSessions(userId);
  }

  /** Abre una sesión: access token con los roles y refresh token nuevo. */
  private IssuedSession startSession(User user) {
    var refresh = refreshTokens.startSession(user.getId());
    return new IssuedSession(accessTokenFor(user), refresh.value(), refresh.expiresAt());
  }

  private AccessTokenResponse accessTokenFor(User user) {
    var roles = user.getRoles().stream().map(Enum::name).toList();
    var token = tokens.issueAccessToken(user.getId(), user.getEmail(), roles);
    return new AccessTokenResponse(token, tokens.accessTokenSeconds());
  }
}
