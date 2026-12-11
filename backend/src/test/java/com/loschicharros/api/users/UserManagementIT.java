package com.loschicharros.api.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.support.AuthTokens;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Buscar cuentas, ver su ficha, desactivarlas y cambiar su email y sus roles (H26, #190). */
class UserManagementIT extends AbstractIntegrationTest {

  private static final String USERS = "/api/v1/admin/users";
  private static final String PASSWORD = "una-contrasena-larga";

  @Autowired private JdbcTemplate jdbc;
  @Autowired private JwtDecoder jwtDecoder;

  @Test
  void shouldSearchByNameWithoutAccentsAndByEmail() throws Exception {
    // Dado: dos cuentas con persona y el administrador inicial, sin persona
    authTokens.adminId();
    account("lucia.m@correo.example", "Lucía", "Marrero Cabrera", Role.MEMBER);
    account("javi@club.example", "Javier", "Hernández Luis", Role.COACH);

    // Cuando y entonces: sin tildes ni mayúsculas, por apellido, nombre completo y email
    search("lucia").andExpect(jsonPath("$.content[*].email", contains("lucia.m@correo.example")));
    search("HERNANDEZ").andExpect(jsonPath("$.content[*].email", contains("javi@club.example")));
    search("javier hernández luis")
        .andExpect(jsonPath("$.content[*].email", contains("javi@club.example")));
    search("club.example").andExpect(jsonPath("$.content[*].email", contains("javi@club.example")));
    search("loschicharros")
        .andExpect(jsonPath("$.content[*].email", contains(AuthTokens.ADMIN_EMAIL)));
    // los comodines de LIKE se buscan tal cual
    search("%").andExpect(jsonPath("$.totalElements").value(0));
    // sin texto, todas por email
    search("")
        .andExpect(
            jsonPath(
                "$.content[*].email",
                contains(AuthTokens.ADMIN_EMAIL, "javi@club.example", "lucia.m@correo.example")));
  }

  @Test
  void shouldFilterByRole() throws Exception {
    authTokens.adminId();
    account("lucia.m@correo.example", "Lucía", "Marrero Cabrera", Role.MEMBER);
    account("javi@club.example", "Javier", "Hernández Luis", Role.MEMBER, Role.COACH);

    mockMvc
        .perform(admin(get(USERS).param("role", "COACH")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[*].email", contains("javi@club.example")));
    mockMvc
        .perform(admin(get(USERS).param("role", "MEMBER").param("search", "lucia")))
        .andExpect(jsonPath("$.content[*].email", contains("lucia.m@correo.example")));

    // Un rol que no existe: 400 en el parámetro
    mockMvc
        .perform(admin(get(USERS).param("role", "CAPITAN")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("role"));
  }

  @Test
  void shouldShowAccountDetail() throws Exception {
    var id = account("javi@club.example", "Javier", "Hernández Luis", Role.COACH);
    jdbc.update("UPDATE users SET password_hash = NULL WHERE id = ?", id);
    mockMvc
        .perform(admin(post(USERS + "/" + id + "/invitation")))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(admin(get(USERS + "/" + id)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("javi@club.example"))
        .andExpect(jsonPath("$.person.firstName").value("Javier"))
        .andExpect(jsonPath("$.roles", contains("COACH")))
        .andExpect(jsonPath("$.invitationPending").value(true))
        .andExpect(jsonPath("$.invitationExpiresAt").isNotEmpty());

    mockMvc.perform(admin(get(USERS + "/999999"))).andExpect(status().isNotFound());
  }

  @Test
  void shouldChangeEmailAndRejectOneInUse() throws Exception {
    var id = account("javi@club.example", "Javier", "Hernández Luis", Role.COACH);
    account("lucia.m@correo.example", "Lucía", "Marrero Cabrera", Role.MEMBER);

    // Normalizado, como al crearla
    mockMvc
        .perform(patchAccount(id, "{\"email\":\"Javier.H@Club.example\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("javier.h@club.example"))
        .andExpect(jsonPath("$.active").value(true));

    // Uno que ya usa otra cuenta: 409 en el campo y no cambia
    mockMvc
        .perform(patchAccount(id, "{\"email\":\"LUCIA.M@correo.example\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errors[0].field").value("email"));
    assertThat(emailOf(id)).isEqualTo("javier.h@club.example");

    // Sin nada que cambiar, vacío o mal escrito: 400
    mockMvc.perform(patchAccount(id, "{}")).andExpect(status().isBadRequest());
    mockMvc.perform(patchAccount(id, "{\"email\":\"  \"}")).andExpect(status().isBadRequest());
    mockMvc
        .perform(patchAccount(id, "{\"email\":\"no-es-un-email\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("email"));
  }

  @Test
  void shouldEndSessionsWhenDeactivated() throws Exception {
    // Dado: el entrenador ha entrado y tiene su cookie
    var id = account("javi@club.example", "Javier", "Hernández Luis", Role.COACH);
    var cookie = refreshCookie(login("javi@club.example").andReturn());

    // Cuando
    mockMvc
        .perform(patchAccount(id, "{\"active\":false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.active").value(false));

    // Entonces: ni renueva la sesión ni vuelve a entrar
    mockMvc
        .perform(post("/api/v1/auth/refresh").cookie(cookie))
        .andExpect(status().isUnauthorized());
    login("javi@club.example").andExpect(status().isUnauthorized());

    // Reactivada, entra de nuevo, pero la sesión anterior no vuelve
    mockMvc
        .perform(patchAccount(id, "{\"active\":true}"))
        .andExpect(jsonPath("$.active").value(true));
    login("javi@club.example").andExpect(status().isOk());
    mockMvc
        .perform(post("/api/v1/auth/refresh").cookie(cookie))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldNeverLeaveClubWithoutActiveAdmin() throws Exception {
    // Dado: el único administrador activo (otro desactivado no cuenta)
    var me = authTokens.adminId();
    authTokens.createUser("antiguo@loschicharros.test", PASSWORD, false, Role.ADMIN);

    // Cuando y entonces: ni se desactiva ni se quita el rol, y no cambia nada
    mockMvc
        .perform(patchAccount(me, "{\"active\":false}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errors[0].field").value("active"));
    mockMvc
        .perform(roles(me, "MEMBER"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errors[0].field").value("roles"));
    assertThat(jdbc.queryForObject("SELECT active FROM users WHERE id = ?", Boolean.class, me))
        .isTrue();
    assertThat(rolesOf(me)).containsExactly("ADMIN");

    // Con otro administrador activo, sí
    authTokens.createUser("otra@loschicharros.test", PASSWORD, true, Role.ADMIN);
    mockMvc
        .perform(roles(me, "MEMBER"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roles", contains("MEMBER")));
  }

  @Test
  void shouldKeepGuardianRoleAndRejectItByHand() throws Exception {
    var id = account("tutora@correo.example", "Carmen", "Díaz Alonso", Role.MEMBER, Role.GUARDIAN);

    mockMvc
        .perform(roles(id, "GUARDIAN", "MEMBER"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("roles"));

    // Lo que se pide sustituye al resto, pero el de tutor se conserva
    mockMvc
        .perform(roles(id, "COACH"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roles", contains("GUARDIAN", "COACH")));
    mockMvc
        .perform(roles(id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roles", contains("GUARDIAN")));
    assertThat(rolesOf(id)).containsExactly("GUARDIAN");

    // Una cuenta sin tutelas no se puede quedar sin roles
    var other = account("javi@club.example", "Javier", "Hernández Luis", Role.COACH);
    mockMvc
        .perform(roles(other))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("roles"));
    assertThat(rolesOf(other)).containsExactly("COACH");
  }

  @Test
  void shouldPutNewRoleInNextAccessToken() throws Exception {
    // Dado: un socio
    var id = account("lucia.m@correo.example", "Lucía", "Marrero Cabrera", Role.MEMBER);

    // Cuando: le añado el rol de entrenador
    mockMvc
        .perform(roles(id, "MEMBER", "COACH"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roles", contains("MEMBER", "COACH")));

    // Entonces: al volver a entrar, el token lleva los dos
    var response = login("lucia.m@correo.example").andReturn().getResponse().getContentAsString();
    var jwt = jwtDecoder.decode(JsonPath.read(response, "$.accessToken"));
    assertThat(jwt.getClaimAsStringList("roles")).containsExactly("MEMBER", "COACH");
  }

  @Test
  void shouldForbidAccountsWithoutAdminRole() throws Exception {
    var id = account("javi@club.example", "Javier", "Hernández Luis", Role.COACH);
    var coordinatorId =
        authTokens.createUser("coordina@loschicharros.test", PASSWORD, true, Role.COORDINATOR);
    var coordinator = authTokens.bearer(coordinatorId, List.of("COORDINATOR"));

    mockMvc
        .perform(get(USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, coordinator))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            patch(USERS + "/" + id)
                .header(HttpHeaders.AUTHORIZATION, coordinator)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            put(USERS + "/" + id + "/roles")
                .header(HttpHeaders.AUTHORIZATION, coordinator)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roles\":[\"ADMIN\"]}"))
        .andExpect(status().isForbidden());
    assertThat(rolesOf(id)).containsExactly("COACH");
  }

  private ResultActions search(String text) throws Exception {
    return mockMvc.perform(admin(get(USERS).param("search", text))).andExpect(status().isOk());
  }

  private MockHttpServletRequestBuilder patchAccount(long id, String json) {
    return admin(patch(USERS + "/" + id)).contentType(MediaType.APPLICATION_JSON).content(json);
  }

  private MockHttpServletRequestBuilder roles(long id, String... roles) {
    var list = roles.length == 0 ? "" : "\"" + String.join("\",\"", roles) + "\"";
    return admin(put(USERS + "/" + id + "/roles"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"roles\":[" + list + "]}");
  }

  private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, authTokens.admin());
  }

  private ResultActions login(String email) throws Exception {
    return mockMvc.perform(
        post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)));
  }

  /** Cuenta activa, con contraseña y enlazada a una persona nueva. */
  private long account(String email, String firstName, String lastName, Role... roles) {
    var id = authTokens.createUser(email, PASSWORD, true, roles);
    jdbc.update(
        "INSERT INTO people (first_name, last_name, image_consent, created_at, updated_at)"
            + " VALUES (?, ?, FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName);
    var personId = jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    return id;
  }

  private String emailOf(long id) {
    return jdbc.queryForObject("SELECT email FROM users WHERE id = ?", String.class, id);
  }

  private List<String> rolesOf(long id) {
    return jdbc.queryForList(
        "SELECT role FROM user_roles WHERE user_id = ? ORDER BY role", String.class, id);
  }

  private static Cookie refreshCookie(MvcResult result) {
    var header = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
    return new Cookie(
        "refresh_token", header.substring("refresh_token=".length(), header.indexOf(';')));
  }
}
