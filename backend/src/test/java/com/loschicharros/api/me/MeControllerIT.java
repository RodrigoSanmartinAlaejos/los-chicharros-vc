package com.loschicharros.api.me;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/** Ver y cambiar mis datos y mi contraseña desde «Mi perfil» (H29, #193). */
class MeControllerIT extends AbstractIntegrationTest {

  private static final String ME = "/api/v1/me";
  private static final String EMAIL = "lucia.m@correo.example";
  private static final String PASSWORD = "una-contrasena-larga";
  private static final String NEW_PASSWORD = "otra-contrasena-mas-larga";

  @Autowired private JdbcTemplate jdbc;

  @Test
  void shouldShowMyAccountAndPerson() throws Exception {
    var id = member();
    jdbc.update("UPDATE people SET phone = '612 345 678'");

    mockMvc
        .perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer(id)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id))
        .andExpect(jsonPath("$.email").value(EMAIL))
        .andExpect(jsonPath("$.roles", contains("MEMBER")))
        .andExpect(jsonPath("$.person.firstName").value("Lucía"))
        .andExpect(jsonPath("$.person.phone").value("612 345 678"))
        .andExpect(jsonPath("$.person.imageConsent").value(false));

    mockMvc.perform(get(ME)).andExpect(status().isUnauthorized());
  }

  @Test
  void shouldChangeMyPhoneAndConsent() throws Exception {
    var id = member();

    // Cuando
    mockMvc
        .perform(update(id, "{\"phone\":\" +34 612 345 678 \",\"imageConsent\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.person.phone").value("+34 612 345 678"))
        .andExpect(jsonPath("$.person.imageConsent").value(true));

    // Entonces: guardado, y el administrador lo ve en Personas
    var personId = jdbc.queryForObject("SELECT person_id FROM users WHERE id = ?", Long.class, id);
    mockMvc
        .perform(
            get("/api/v1/people/" + personId).header(HttpHeaders.AUTHORIZATION, authTokens.admin()))
        .andExpect(jsonPath("$.phone").value("+34 612 345 678"));

    // Vacío lo borra
    mockMvc
        .perform(update(id, "{\"phone\":\"\",\"imageConsent\":false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.person.phone").doesNotExist());
    assertThat(jdbc.queryForObject("SELECT phone FROM people", String.class)).isNull();
  }

  @Test
  void shouldRejectInvalidPhoneAndAccountWithoutPerson() throws Exception {
    var id = member();

    mockMvc
        .perform(update(id, "{\"phone\":\"612-345\",\"imageConsent\":false}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("phone"));
    mockMvc
        .perform(update(id, "{\"phone\":\"612345678\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("imageConsent"));
    assertThat(jdbc.queryForObject("SELECT phone FROM people", String.class)).isNull();

    // El administrador inicial no tiene persona
    mockMvc
        .perform(
            put(ME)
                .header(HttpHeaders.AUTHORIZATION, authTokens.admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"612345678\",\"imageConsent\":false}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void shouldChangePasswordAndCloseOtherSessions() throws Exception {
    // Dado: la misma cuenta con sesión en dos dispositivos
    var id = member();
    var phone = refreshCookie(login(PASSWORD).andReturn());
    login(PASSWORD).andExpect(status().isOk());

    // Cuando: cambia la contraseña desde el portátil
    var result =
        mockMvc
            .perform(password(id, PASSWORD, NEW_PASSWORD))
            .andExpect(status().isNoContent())
            .andExpect(
                header()
                    .string(
                        HttpHeaders.SET_COOKIE,
                        Matchers.allOf(
                            Matchers.startsWith("refresh_token="),
                            Matchers.containsString("Path=/api/v1/auth"),
                            Matchers.containsString("HttpOnly"))))
            .andReturn();
    var laptop = refreshCookie(result);

    // Entonces: la sesión del móvil ya no sirve, y que lo intente no cierra la nueva
    mockMvc
        .perform(post("/api/v1/auth/refresh").cookie(phone))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(post("/api/v1/auth/refresh").cookie(laptop)).andExpect(status().isOk());

    // y solo sirve la contraseña nueva
    login(PASSWORD).andExpect(status().isUnauthorized());
    login(NEW_PASSWORD).andExpect(status().isOk());
  }

  @Test
  void shouldRejectWrongCurrentPasswordAndCountItAsFailure() throws Exception {
    var id = member();
    var hash = passwordHash(id);

    mockMvc
        .perform(password(id, "no-es-la-contrasena", NEW_PASSWORD))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("currentPassword"));
    assertThat(passwordHash(id)).isEqualTo(hash);

    // Nueva demasiado corta o igual que la actual
    mockMvc
        .perform(password(id, PASSWORD, "corta"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("newPassword"));
    mockMvc
        .perform(password(id, PASSWORD, PASSWORD))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("newPassword"));

    // Cuatro fallos más bloquean ese email desde esta IP, también en el perfil
    for (var i = 0; i < 4; i++) {
      mockMvc.perform(password(id, "no-es-la-contrasena", NEW_PASSWORD));
    }
    mockMvc
        .perform(password(id, PASSWORD, NEW_PASSWORD))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("currentPassword"));
    assertThat(passwordHash(id)).isEqualTo(hash);
    login(PASSWORD).andExpect(status().isUnauthorized());
    // y le llega el aviso de intentos fallidos (H25)
    assertThat(emailSender.sent()).hasSize(1);
  }

  @Test
  void shouldKeepPhoneOutOfPublicResponses() throws Exception {
    // Dado: una jugadora con teléfono en la plantilla de un equipo del club
    var admin = authTokens.admin();
    var person =
        created(
            mockMvc.perform(
                post("/api/v1/people")
                    .header(HttpHeaders.AUTHORIZATION, admin)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"firstName\":\"Lucía\",\"lastName\":\"Marrero\","
                            + "\"phone\":\"612 345 678\"}")));
    mockMvc
        .perform(get("/api/v1/people/" + person).header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(jsonPath("$.phone").value("612 345 678"));
    var season =
        created(
            mockMvc.perform(
                post("/api/v1/seasons")
                    .header(HttpHeaders.AUTHORIZATION, admin)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"name\":\"2026-27\",\"startDate\":\"2026-09-01\","
                            + "\"endDate\":\"2027-06-30\"}")));
    var category =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE'", Long.class);
    var team =
        created(
            mockMvc.perform(
                post("/api/v1/teams")
                    .header(HttpHeaders.AUTHORIZATION, admin)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"seasonId\":%d,\"categoryId\":%d,\"name\":\"Cadete A\",\"ownClub\":true}"
                            .formatted(season, category))));
    mockMvc
        .perform(
            post("/api/v1/teams/" + team + "/roster")
                .header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"personId\":%d,\"type\":\"PLAYER\",\"shirtNumber\":7}".formatted(person)))
        .andExpect(status().isCreated());

    // Cuando y entonces: la ficha pública del equipo la nombra, pero sin teléfono
    var body =
        mockMvc
            .perform(get("/api/v1/teams/" + team))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(body).contains("Lucía").doesNotContain("612 345 678").doesNotContain("phone");
  }

  private long member() {
    var id = authTokens.createUser(EMAIL, PASSWORD, true, Role.MEMBER);
    jdbc.update(
        "INSERT INTO people (first_name, last_name, image_consent, created_at, updated_at)"
            + " VALUES ('Lucía', 'Marrero Cabrera', FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))");
    jdbc.update("UPDATE users SET person_id = (SELECT MAX(id) FROM people) WHERE id = ?", id);
    return id;
  }

  private String bearer(long id) {
    return authTokens.bearer(id, List.of("MEMBER"));
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder update(
      long id, String json) {
    return put(ME)
        .header(HttpHeaders.AUTHORIZATION, bearer(id))
        .contentType(MediaType.APPLICATION_JSON)
        .content(json);
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder password(
      long id, String current, String next) {
    return put(ME + "/password")
        .header(HttpHeaders.AUTHORIZATION, bearer(id))
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next));
  }

  private ResultActions login(String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(EMAIL, password)));
  }

  private String passwordHash(long id) {
    return jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, id);
  }

  private static long created(ResultActions result) throws Exception {
    var body =
        result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  private static Cookie refreshCookie(MvcResult result) {
    var header = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
    return new Cookie(
        "refresh_token", header.substring("refresh_token=".length(), header.indexOf(';')));
  }
}
