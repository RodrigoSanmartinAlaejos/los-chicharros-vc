package com.loschicharros.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Aviso por email de intentos fallidos (H25, #189). */
class FailedLoginAlertIT extends AbstractIntegrationTest {

  private static final String EMAIL = "marta@correo.example";

  @Test
  void shouldAlertTheOwnerWhenTheAccessIsBlocked() throws Exception {
    // Dado
    authTokens.createUser(EMAIL, "la-contrasena-buena", true, Role.COACH);

    // Cuando: cuatro fallos todavía no avisan; el quinto bloquea y avisa
    failLogins(EMAIL, "203.0.113.7", 4);
    assertThat(emailSender.sent()).isEmpty();
    failLogins(EMAIL, "203.0.113.7", 1);

    // Entonces: un email con el enlace para cambiar la contraseña y sin la IP
    assertThat(emailSender.sent()).hasSize(1);
    var email = emailSender.sent().getFirst();
    assertThat(email.to()).isEqualTo(EMAIL);
    assertThat(email.subject()).isEqualTo(FailedLoginAlert.SUBJECT);
    assertThat(email.text())
        .contains("http://localhost:4200/recuperar-contrasena")
        .contains("hora de Canarias")
        .doesNotContain("203.0.113.7")
        .doesNotContain("contrasena-mala");
    assertThat(email.html()).doesNotContain("203.0.113.7");
  }

  @Test
  void shouldNotAlertAgainWithinFifteenMinutesEvenFromAnotherIp() throws Exception {
    authTokens.createUser(EMAIL, "la-contrasena-buena", true, Role.COACH);

    failLogins(EMAIL, "203.0.113.7", 10);
    failLogins(EMAIL, "198.51.100.4", 5);

    assertThat(emailSender.sent()).hasSize(1);
  }

  @Test
  void shouldNotAlertWithoutAnAccountThatCanLogIn() throws Exception {
    authTokens.createUser("pendiente@correo.example", null, true, Role.MEMBER);

    failLogins("nadie@correo.example", "203.0.113.7", 5);
    failLogins("pendiente@correo.example", "203.0.113.7", 5);

    assertThat(emailSender.sent()).isEmpty();
  }

  private void failLogins(String email, String ip, int times) throws Exception {
    for (var i = 0; i < times; i++) {
      mockMvc
          .perform(
              post("/api/v1/auth/login")
                  .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                  })
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"email\":\"" + email + "\",\"password\":\"contrasena-mala\"}"))
          .andExpect(status().isUnauthorized());
    }
  }
}
