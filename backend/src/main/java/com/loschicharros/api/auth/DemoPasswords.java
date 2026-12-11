package com.loschicharros.api.auth;

import com.loschicharros.api.users.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Pone la contraseña de {@code DEMO_PASSWORD} a los usuarios de demo de cada rol (T18), que la
 * semilla de {@code db/demo} crea sin contraseña. Solo existe en {@code dev} y {@code staging}: la
 * contraseña no está en el repositorio y esas cuentas nunca llegan a {@code prod}. Sin la variable,
 * avisa y no toca nada; con una contraseña corta, la API no arranca.
 */
@Component
@Profile({"dev", "staging"})
public class DemoPasswords implements ApplicationRunner {

  /** Dominio reservado de las cuentas de demo; solo se tocan las que terminan así. */
  public static final String DOMAIN = "@demo.loschicharros.test";

  private static final Logger log = LoggerFactory.getLogger(DemoPasswords.class);

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final String password;

  public DemoPasswords(
      UserRepository users,
      PasswordEncoder passwordEncoder,
      @Value("${app.demo.password:}") String password) {
    this.users = users;
    this.passwordEncoder = passwordEncoder;
    this.password = password;
  }

  @Override
  public void run(ApplicationArguments args) {
    apply();
  }

  /** Pone la contraseña a las cuentas de demo que no la tienen ya. Devuelve cuántas cambió. */
  public int apply() {
    var demo = users.findByEmailEndingWith(DOMAIN);
    if (password == null || password.isBlank()) {
      if (!demo.isEmpty()) {
        log.warn("DEMO_PASSWORD está vacía: los usuarios de demo no pueden entrar");
      }
      return 0;
    }
    if (password.length() < AdminBootstrap.MIN_PASSWORD_LENGTH) {
      throw new IllegalStateException(
          "DEMO_PASSWORD tiene "
              + password.length()
              + " caracteres y tiene que tener al menos "
              + AdminBootstrap.MIN_PASSWORD_LENGTH);
    }
    var changed =
        demo.stream()
            .filter(user ->
                user.getPasswordHash() == null
                    || !passwordEncoder.matches(password, user.getPasswordHash()))
            .toList();
    changed.forEach(user -> user.changePassword(passwordEncoder.encode(password)));
    users.saveAll(changed);
    if (!changed.isEmpty()) {
      log.info("Contraseña de demo puesta a {} usuarios de demo", changed.size());
    }
    return changed.size();
  }
}
