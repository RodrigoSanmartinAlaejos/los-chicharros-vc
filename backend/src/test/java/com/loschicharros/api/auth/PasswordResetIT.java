package com.loschicharros.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.AccountTokenService;
import com.loschicharros.api.users.AccountTokenType;
import com.loschicharros.api.users.Role;
import com.loschicharros.api.users.UserRepository;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** Recuperar la contraseña (H24, #188). */
class PasswordResetIT extends AbstractIntegrationTest {

  private static final String RESET = "/api/v1/auth/password-reset";
  private static final String CONFIRM = RESET + "/confirm";
  private static final String EMAIL = "marta@correo.example";
  private static final String OLD = "la-contrasena-de-antes";
  private static final String NEW = "una-contrasena-nueva";
  private static final Pattern LINK =
      Pattern.compile("http://localhost:4200/nueva-contrasena\\?token=([A-Za-z0-9_-]{43})");

  @Autowired private AccountTokenService accountTokens;
  @Autowired private UserRepository users;
  @Autowired private LoginAttempts attempts;
  @Autowired private JdbcTemplate jdbc;

  @Test
  void shouldSendOneHourLinkToAccountThatCanLogIn() throws Exception {
    // Dado
    authTokens.createUser(EMAIL, OLD, true, Role.COACH);
    var before = Instant.now();

    // Cuando: con otras mayúsculas
    request("Marta@Correo.example").andExpect(status().isAccepted());

    // Entonces: un email con un enlace cuyo token solo está guardado como hash, de una hora
    assertThat(emailSender.sent()).hasSize(1);
    var email = emailSender.sent().getFirst();
    assertThat(email.to()).isEqualTo(EMAIL);
    assertThat(email.subject()).isEqualTo(PasswordResetMail.SUBJECT);
    assertThat(email.text()).contains("caduca el").contains("tu contraseña no cambia");
    var token = tokenIn(email.text());
    var expiresAt =
        jdbc.queryForObject(
                "SELECT expires_at FROM account_tokens WHERE token_hash = ? AND type ="
                    + " 'PASSWORD_RESET'",
                Timestamp.class,
                AccountTokenService.hash(token))
            .toInstant();
    assertThat(expiresAt)
        .isBetween(before.plus(Duration.ofMinutes(59)), Instant.now().plus(Duration.ofHours(1)));
  }

  @Test
  void shouldAnswerTheSameAndSendNothingWhenTheAccountCannotLogIn() throws Exception {
    // Dado: una cuenta desactivada y otra con la invitación pendiente
    authTokens.createUser("baja@correo.example", OLD, false, Role.MEMBER);
    authTokens.createUser("pendiente@correo.example", null, true, Role.MEMBER);

    // Cuando / Entonces
    request("nadie@correo.example").andExpect(status().isAccepted());
    request("baja@correo.example").andExpect(status().isAccepted());
    request("pendiente@correo.example").andExpect(status().isAccepted());
    assertThat(emailSender.sent()).isEmpty();
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM account_tokens", Integer.class)).isZero();
  }

  @Test
  void shouldRejectMalformedEmail() throws Exception {
    request("no-es-un-email")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("email"));
  }

  @Test
  void shouldChangePasswordCloseAllSessionsAndForgetFailures() throws Exception {
    // Dado: una sesión abierta y un fallo de login
    authTokens.createUser(EMAIL, OLD, true, Role.COACH);
    var session = login(OLD).andExpect(status().isOk()).andReturn().getResponse();
    var oldRefresh = session.getCookie(AuthController.COOKIE).getValue();
    attempts.recordFailure(EMAIL, "127.0.0.1");
    request(EMAIL);
    var token = tokenIn(emailSender.sent().getFirst().text());

    // Cuando
    confirm(token, NEW).andExpect(status().isNoContent());

    // Entonces: la nueva sirve, la antigua no, la sesión anterior se cerró y el enlace está usado
    login(NEW).andExpect(status().isOk());
    login(OLD).andExpect(status().isUnauthorized());
    mockMvc
        .perform(post("/api/v1/auth/refresh").cookie(new Cookie(AuthController.COOKIE, oldRefresh)))
        .andExpect(status().isUnauthorized());
    expectInvalidLink(confirm(token, "otra-contrasena-larga"));
  }

  @Test
  void shouldRejectExpiredVoidedOrOtherTypeLinksWithTheSameError() throws Exception {
    // Dado
    var id = authTokens.createUser(EMAIL, OLD, true, Role.MEMBER);
    var user = users.findById(id).orElseThrow();
    var voided = accountTokens.issue(user, AccountTokenType.PASSWORD_RESET).value();
    var expired = accountTokens.issue(user, AccountTokenType.PASSWORD_RESET).value();
    jdbc.update(
        "UPDATE account_tokens SET expires_at = ? WHERE token_hash = ?",
        Timestamp.from(Instant.now().minusSeconds(1)),
        AccountTokenService.hash(expired));
    var invitation = accountTokens.issue(user, AccountTokenType.INVITATION).value();

    // Cuando / Entonces
    expectInvalidLink(confirm(voided, NEW));
    expectInvalidLink(confirm(expired, NEW));
    expectInvalidLink(confirm(invitation, NEW));
    expectInvalidLink(confirm("token-que-no-existe-de-ningun-enlace-ni-de-otro", NEW));
    login(OLD).andExpect(status().isOk());
  }

  @Test
  void shouldRejectShortPasswordAndKeepTheLink() throws Exception {
    authTokens.createUser(EMAIL, OLD, true, Role.MEMBER);
    request(EMAIL);
    var token = tokenIn(emailSender.sent().getFirst().text());

    confirm(token, "corta")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("password"));

    confirm(token, NEW).andExpect(status().isNoContent());
  }

  private ResultActions request(String email) throws Exception {
    return mockMvc.perform(
        post(RESET)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + email + "\"}"));
  }

  private ResultActions confirm(String token, String password) throws Exception {
    return mockMvc.perform(
        post(CONFIRM)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}"));
  }

  private ResultActions login(String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + EMAIL + "\",\"password\":\"" + password + "\"}"));
  }

  private static void expectInvalidLink(ResultActions result) throws Exception {
    result
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("token"))
        .andExpect(jsonPath("$.errors[0].message").value(PasswordResetService.INVALID_LINK));
  }

  private static String tokenIn(String text) {
    var matcher = LINK.matcher(text);
    assertThat(matcher.find()).as("el email lleva el enlace de recuperación").isTrue();
    return matcher.group(1);
  }
}
