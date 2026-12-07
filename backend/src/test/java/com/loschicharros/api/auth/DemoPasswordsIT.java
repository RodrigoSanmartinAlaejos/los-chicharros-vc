package com.loschicharros.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import com.loschicharros.api.users.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Contraseña de los usuarios de demo (T18, #216). En los tests el componente no existe (solo en
 * {@code dev} y {@code staging}): se crea a mano con la contraseña de cada caso.
 */
class DemoPasswordsIT extends AbstractIntegrationTest {

  private static final String DEMO = "socio" + DemoPasswords.DOMAIN;
  private static final String PASSWORD = "contrasena-de-demo";

  @Autowired private UserRepository users;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private JdbcTemplate jdbc;

  @Test
  void shouldSetPasswordOnlyOnDemoAccounts() {
    // Dado: una cuenta de demo sin contraseña y otra que no es de demo, también sin contraseña
    authTokens.createUser(DEMO, null, true, Role.MEMBER);
    authTokens.createUser("invitada@loschicharros.test", null, true, Role.MEMBER);

    // Cuando
    var changed = demoPasswords(PASSWORD).apply();

    // Entonces: solo cambia la de demo, que ya puede entrar
    assertThat(changed).isOne();
    assertThat(passwordEncoder.matches(PASSWORD, hashOf(DEMO))).isTrue();
    assertThat(hashOf("invitada@loschicharros.test")).isNull();
  }

  @Test
  void shouldNotRehashWhenPasswordIsAlreadySet() {
    authTokens.createUser(DEMO, PASSWORD, true, Role.MEMBER);
    var hash = hashOf(DEMO);

    assertThat(demoPasswords(PASSWORD).apply()).isZero();
    assertThat(hashOf(DEMO)).isEqualTo(hash);
  }

  @Test
  void shouldChangePasswordWhenVariableChanges() {
    authTokens.createUser(DEMO, PASSWORD, true, Role.MEMBER);

    assertThat(demoPasswords("otra-contrasena-de-demo").apply()).isOne();
    assertThat(passwordEncoder.matches("otra-contrasena-de-demo", hashOf(DEMO))).isTrue();
  }

  @Test
  void shouldDoNothingWithoutVariable() {
    authTokens.createUser(DEMO, null, true, Role.MEMBER);

    assertThat(demoPasswords("").apply()).isZero();
    assertThat(hashOf(DEMO)).isNull();
  }

  @Test
  void shouldRejectShortPassword() {
    authTokens.createUser(DEMO, null, true, Role.MEMBER);

    assertThatThrownBy(() -> demoPasswords("corta").apply())
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("DEMO_PASSWORD tiene 5 caracteres");
  }

  private DemoPasswords demoPasswords(String password) {
    return new DemoPasswords(users, passwordEncoder, password);
  }

  private String hashOf(String email) {
    return jdbc.queryForObject(
        "SELECT password_hash FROM users WHERE email = ?", String.class, email);
  }
}
