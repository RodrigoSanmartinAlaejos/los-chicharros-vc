package com.loschicharros.api.auth;

import com.loschicharros.api.auth.dto.PasswordResetConfirmRequest;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.users.AccountTokenService;
import com.loschicharros.api.users.AccountTokenType;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recuperar la contraseña (H24). Nada de lo que responde dice si un email tiene cuenta (RNF-38):
 * pedirlo siempre va bien, y un enlace que no sirve da siempre el mismo error.
 */
@Service
@Transactional(readOnly = true)
public class PasswordResetService {

  /** El mismo mensaje para cualquier enlace que no sirve, sin decir por qué (RNF-38). */
  static final String INVALID_LINK =
      "El enlace no sirve: ha caducado o ya se usó. Pide uno nuevo desde «¿Has olvidado tu"
          + " contraseña?»";

  private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

  private final UserRepository users;
  private final AccountTokenService accountTokens;
  private final RefreshTokenService refreshTokens;
  private final LoginAttempts attempts;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher events;

  public PasswordResetService(
      UserRepository users,
      AccountTokenService accountTokens,
      RefreshTokenService refreshTokens,
      LoginAttempts attempts,
      PasswordEncoder passwordEncoder,
      ApplicationEventPublisher events) {
    this.users = users;
    this.accountTokens = accountTokens;
    this.refreshTokens = refreshTokens;
    this.attempts = attempts;
    this.passwordEncoder = passwordEncoder;
    this.events = events;
  }

  /**
   * Si el email es de una cuenta que puede entrar, le envía un enlace de una hora y anula los
   * anteriores. Si no (no existe, está desactivada o tiene la invitación pendiente), no hace nada.
   *
   * @param email email que escribió la persona
   */
  @Transactional
  public void request(String email) {
    users
        .findByEmail(User.normalizeEmail(email))
        .filter(User::canLogIn)
        .ifPresent(user -> {
          var issued = accountTokens.issue(user, AccountTokenType.PASSWORD_RESET);
          var firstName = user.getPerson() == null ? "" : user.getPerson().getFirstName();
          events.publishEvent(
              new PasswordResetIssued(
                  user.getEmail(), firstName, issued.value(), issued.expiresAt()));
          log.info("Enlace de recuperación enviado al usuario {}", user.getId());
        });
  }

  /**
   * Pone la contraseña nueva, marca el enlace como usado, cierra todas las sesiones de la cuenta y
   * olvida sus fallos de login. No inicia la sesión: se entra después con la contraseña nueva.
   *
   * @throws InvalidFieldException en {@code token} si el enlace no existe, caducó, ya se usó o se
   *     anuló, o si la cuenta ya no puede entrar; siempre el mismo mensaje
   */
  @Transactional
  public void confirm(PasswordResetConfirmRequest request) {
    var user =
        accountTokens
            .consume(request.token(), AccountTokenType.PASSWORD_RESET)
            .filter(User::canLogIn)
            .orElseThrow(() -> new InvalidFieldException("token", INVALID_LINK));
    user.changePassword(passwordEncoder.encode(request.password()));
    refreshTokens.endAllSessions(user.getId());
    attempts.forgetEmail(user.getEmail());
    log.info("Contraseña recuperada por el usuario {}", user.getId());
  }
}
