package com.loschicharros.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.AccountTokenService;
import com.loschicharros.api.users.AccountTokenType;
import com.loschicharros.api.users.Role;
import com.loschicharros.api.users.UserRepository;
import java.sql.Timestamp;
import java.time.Instant;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.ResultActions;

/** Aceptar la invitación y crear la contraseña (H23, #187). */
class InvitationAcceptIT extends AbstractIntegrationTest {

  private static final String ACCEPT = "/api/v1/auth/invitation/accept";
  private static final String EMAIL = "javi@correo.example";
  private static final String PASSWORD = "una-contrasena-nueva";

  @Autowired private AccountTokenService accountTokens;
  @Autowired private UserRepository users;
  @Autowired private JdbcTemplate jdbc;
  @Autowired private JwtDecoder jwtDecoder;

  @Test
  void shouldSetPasswordAndStartSession() throws Exception {
    // Dado: una cuenta de entrenador con la invitación pendiente
    var id = invitedUser(Role.COACH, Role.MEMBER);
    var token = invite(id);

    // Cuando: sin sesión
    var response =
        accept(token, PASSWORD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.expiresIn").value(900))
            .andExpect(
                header()
                    .string(
                        HttpHeaders.SET_COOKIE,
                        Matchers.allOf(
                            Matchers.startsWith("refresh_token="),
                            Matchers.containsString("HttpOnly"),
                            Matchers.containsString("Path=/api/v1/auth"))))
            .andReturn()
            .getResponse()
            .getContentAsString();

    // Entonces: el access token lleva sus roles, el enlace queda usado y ya entra con el login
    var jwt = jwtDecoder.decode(JsonPath.read(response, "$.accessToken"));
    assertThat(jwt.getSubject()).isEqualTo(String.valueOf(id));
    assertThat(jwt.getClaimAsStringList("roles")).containsExactlyInAnyOrder("MEMBER", "COACH");
    assertThat(usedAt(token)).isNotNull();
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM refresh_tokens WHERE user_id = ?", Integer.class, id))
        .isEqualTo(1);
    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + EMAIL + "\",\"password\":\"" + PASSWORD + "\"}"))
        .andExpect(status().isOk());

    // y el mismo enlace ya no sirve
    expectInvalidLink(accept(token, "otra-contrasena-larga"));
  }

  @Test
  void shouldRejectExpiredLinkWithoutSayingWhy() throws Exception {
    var id = invitedUser(Role.MEMBER);
    var token = invite(id);
    jdbc.update(
        "UPDATE account_tokens SET expires_at = ?", Timestamp.from(Instant.now().minusSeconds(1)));

    expectInvalidLink(accept(token, PASSWORD));
    assertThat(passwordOf(id)).isNull();
  }

  @Test
  void shouldRejectUnknownLinkWithTheSameError() throws Exception {
    invite(invitedUser(Role.MEMBER));

    expectInvalidLink(accept("token-que-no-existe-de-ningun-enlace-ni-de-otro", PASSWORD));
  }

  @Test
  void shouldRejectLinkVoidedByResending() throws Exception {
    // Dado: el administrador reenvió la invitación
    var id = invitedUser(Role.MEMBER);
    var first = invite(id);
    var second = invite(id);

    // Cuando / Entonces: el primer enlace ya no sirve y el segundo sí
    expectInvalidLink(accept(first, PASSWORD));
    accept(second, PASSWORD).andExpect(status().isOk());
  }

  @Test
  void shouldRejectLinkOfDeactivatedAccount() throws Exception {
    var id = invitedUser(Role.MEMBER);
    var token = invite(id);
    jdbc.update("UPDATE users SET active = FALSE WHERE id = ?", id);

    expectInvalidLink(accept(token, PASSWORD));
    assertThat(usedAt(token)).isNull();
  }

  @Test
  void shouldRejectShortPasswordNextToTheFieldAndKeepTheLink() throws Exception {
    var id = invitedUser(Role.MEMBER);
    var token = invite(id);

    accept(token, "corta")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("password"))
        .andExpect(
            jsonPath("$.errors[0].message")
                .value("La contraseña tiene que tener entre 12 y 128 caracteres"));

    assertThat(usedAt(token)).isNull();
    assertThat(passwordOf(id)).isNull();
    accept(token, PASSWORD).andExpect(status().isOk());
  }

  private long invitedUser(Role... roles) {
    return authTokens.createUser(EMAIL, null, true, roles);
  }

  private String invite(long userId) {
    return accountTokens
        .issue(users.findById(userId).orElseThrow(), AccountTokenType.INVITATION)
        .value();
  }

  private ResultActions accept(String token, String password) throws Exception {
    return mockMvc.perform(
        post(ACCEPT)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}"));
  }

  private static void expectInvalidLink(ResultActions result) throws Exception {
    result
        .andExpect(status().isBadRequest())
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
        .andExpect(jsonPath("$.errors[0].field").value("token"))
        .andExpect(jsonPath("$.errors[0].message").value(AuthService.INVALID_INVITATION));
  }

  private Instant usedAt(String token) {
    var used =
        jdbc.queryForObject(
            "SELECT used_at FROM account_tokens WHERE token_hash = ?",
            Timestamp.class,
            AccountTokenService.hash(token));
    return used == null ? null : used.toInstant();
  }

  private String passwordOf(long userId) {
    return jdbc.queryForObject(
        "SELECT password_hash FROM users WHERE id = ?", String.class, userId);
  }
}
