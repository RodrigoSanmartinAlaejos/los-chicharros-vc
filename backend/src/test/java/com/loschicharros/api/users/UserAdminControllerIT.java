package com.loschicharros.api.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.client.HttpServerErrorException;

/** Crear cuentas, invitar y reenviar la invitación desde el panel (H22, #186). */
class UserAdminControllerIT extends AbstractIntegrationTest {

  private static final String USERS = "/api/v1/admin/users";
  private static final Pattern LINK =
      Pattern.compile("http://localhost:4200/invitacion\\?token=([A-Za-z0-9_-]{43})");

  @Autowired private JdbcTemplate jdbc;

  @Test
  void shouldCreateAccountWithoutPasswordAndSendInvitation() throws Exception {
    // Dado
    var person = person("Ana", "Martín Rodríguez", LocalDate.of(1990, 5, 2));
    var before = Instant.now();

    // Cuando
    var response =
        mockMvc
            .perform(create(person, "Ana.Martin@Correo.example", "MEMBER", "COACH"))
            .andExpect(status().isCreated())
            .andExpect(
                header().string("Location", Matchers.matchesPattern(".*/api/v1/admin/users/\\d+")))
            .andExpect(jsonPath("$.email").value("ana.martin@correo.example"))
            .andExpect(jsonPath("$.person.id").value(person))
            .andExpect(jsonPath("$.person.firstName").value("Ana"))
            .andExpect(jsonPath("$.roles", Matchers.contains("MEMBER", "COACH")))
            .andExpect(jsonPath("$.active").value(true))
            .andExpect(jsonPath("$.invitationPending").value(true))
            .andExpect(jsonPath("$.deletionRequested").value(false))
            .andReturn()
            .getResponse()
            .getContentAsString();

    // Entonces: sin contraseña, con sus roles y una invitación de 7 días
    long id = ((Number) JsonPath.read(response, "$.id")).longValue();
    var expiresAt = Instant.parse(JsonPath.read(response, "$.invitationExpiresAt"));
    assertThat(expiresAt)
        .isBetween(before.plus(Duration.ofDays(7)), Instant.now().plus(Duration.ofDays(7)));
    assertThat(
            jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, id))
        .isNull();
    assertThat(jdbc.queryForObject("SELECT created_by FROM users WHERE id = ?", Long.class, id))
        .isEqualTo(authTokens.adminId());

    // y el email lleva un enlace cuyo token solo está guardado como hash
    assertThat(emailSender.sent()).hasSize(1);
    var email = emailSender.sent().getFirst();
    assertThat(email.to()).isEqualTo("ana.martin@correo.example");
    assertThat(email.subject()).isEqualTo(InvitationMail.SUBJECT);
    assertThat(email.text()).contains("Hola, Ana").contains("caduca el");
    assertThat(email.html()).contains("Crear mi contraseña");
    var token = tokenIn(email.text());
    assertThat(email.html()).contains(token);
    assertThat(storedInvitations(id)).containsExactly(AccountTokenService.hash(token));
    assertThat(jdbc.queryForList("SELECT token_hash FROM account_tokens", String.class))
        .doesNotContain(token);
  }

  @Test
  void shouldRejectMinors() throws Exception {
    var minor = person("Lucía", "Marrero Cabrera", LocalDate.now().minusYears(17));

    mockMvc
        .perform(create(minor, "lucia@correo.example", "MEMBER"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("personId"))
        .andExpect(
            jsonPath("$.errors[0].message", Matchers.containsString("los menores no tienen")));

    assertNothingCreated();
  }

  @Test
  void shouldRejectPersonWithoutBirthDate() throws Exception {
    var coach = person("Carmen", "Lucas Pérez", null);

    mockMvc
        .perform(create(coach, "carmen@correo.example", "COACH"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("personId"))
        .andExpect(jsonPath("$.errors[0].message", Matchers.containsString("fecha de nacimiento")));

    assertNothingCreated();
  }

  @Test
  void shouldRejectGuardianRoleSetByHand() throws Exception {
    var person = person("Ana", "Martín Rodríguez", LocalDate.of(1990, 5, 2));

    mockMvc
        .perform(create(person, "ana@correo.example", "MEMBER", "GUARDIAN"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("roles"));

    assertNothingCreated();
  }

  @Test
  void shouldRejectMissingFields() throws Exception {
    mockMvc
        .perform(
            admin(post(USERS))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"no-es-un-email\",\"roles\":[]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[*].field", Matchers.contains("email", "personId", "roles")));
  }

  @Test
  void shouldRejectEmailUsedByAnotherAccount() throws Exception {
    // Dado
    authTokens.createUser("marta.lopez@correo.example", "contrasena-de-marta", true, Role.COACH);
    var person = person("Javier", "Hernández Luis", LocalDate.of(1992, 1, 8));

    // Cuando / Entonces: el mismo email aunque cambien las mayúsculas
    mockMvc
        .perform(create(person, "Marta.Lopez@correo.example", "COACH"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errors[0].field").value("email"))
        .andExpect(jsonPath("$.errors[0].message").value("Este email ya lo usa otra cuenta"));
    assertThat(emailSender.sent()).isEmpty();
    assertThat(storedInvitations()).isEmpty();
  }

  @Test
  void shouldRejectPersonWhoAlreadyHasAccount() throws Exception {
    var person = person("Ana", "Martín Rodríguez", LocalDate.of(1990, 5, 2));
    mockMvc.perform(create(person, "ana@correo.example", "MEMBER")).andExpect(status().isCreated());

    mockMvc
        .perform(create(person, "ana.otra@correo.example", "MEMBER"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errors[0].field").value("personId"))
        .andExpect(jsonPath("$.errors[0].message").value("Ana Martín Rodríguez ya tiene cuenta"));
  }

  @Test
  void shouldRejectUnknownOrDeletedPerson() throws Exception {
    var deleted = person("Ana", "Martín Rodríguez", LocalDate.of(1990, 5, 2));
    jdbc.update("UPDATE people SET deleted_at = UTC_TIMESTAMP(6) WHERE id = ?", deleted);

    mockMvc
        .perform(create(deleted, "ana@correo.example", "MEMBER"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("personId"));
    mockMvc
        .perform(create(999_999L, "ana@correo.example", "MEMBER"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("personId"));
  }

  @Test
  void shouldCreateAccountEvenIfEmailCannotBeSent() throws Exception {
    // Dado: el proveedor de emails falla (RNF-41)
    emailSender.failWith(
        new HttpServerErrorException(org.springframework.http.HttpStatus.BAD_GATEWAY));
    var person = person("Ana", "Martín Rodríguez", LocalDate.of(1990, 5, 2));

    // Cuando / Entonces
    mockMvc
        .perform(create(person, "ana@correo.example", "MEMBER"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.invitationPending").value(true));
    assertThat(storedInvitations()).hasSize(1);
  }

  @Test
  void shouldResendInvitationAndVoidThePreviousOne() throws Exception {
    // Dado
    var person = person("Javier", "Hernández Luis", LocalDate.of(1992, 1, 8));
    var id = createdId(create(person, "javi@correo.example", "COACH"));
    var first = tokenIn(emailSender.sent().getFirst().text());

    // Cuando
    mockMvc
        .perform(admin(post(USERS + "/" + id + "/invitation")))
        .andExpect(status().isNoContent());

    // Entonces: llega un enlace nuevo y el anterior queda anulado
    assertThat(emailSender.sent()).hasSize(2);
    var second = tokenIn(emailSender.sent().get(1).text());
    assertThat(second).isNotEqualTo(first);
    assertThat(usedAt(first)).isNotNull();
    assertThat(usedAt(second)).isNull();
  }

  @Test
  void shouldNotResendInvitationToAccountWithPassword() throws Exception {
    var id = authTokens.createUser("marta@correo.example", "contrasena-de-marta", true, Role.COACH);

    mockMvc.perform(admin(post(USERS + "/" + id + "/invitation"))).andExpect(status().isConflict());
    mockMvc.perform(admin(post(USERS + "/999999/invitation"))).andExpect(status().isNotFound());
    assertThat(emailSender.sent()).isEmpty();
  }

  @Test
  void shouldListAccountsWithPendingInvitations() throws Exception {
    // Dado
    authTokens.adminId();
    var person = person("Javier", "Hernández Luis", LocalDate.of(1992, 1, 8));
    createdId(create(person, "javi@correo.example", "COACH"));
    authTokens.createUser("caducada@correo.example", null, true, Role.MEMBER);

    // Cuando / Entonces: por email; la invitación sin token vigente no tiene caducidad
    mockMvc
        .perform(admin(get(USERS)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(
            jsonPath(
                "$.content[*].email",
                Matchers.contains(
                    "admin@loschicharros.test", "caducada@correo.example", "javi@correo.example")))
        .andExpect(jsonPath("$.content[0].invitationPending").value(false))
        .andExpect(jsonPath("$.content[0].invitationExpiresAt").doesNotExist())
        .andExpect(jsonPath("$.content[0].person").doesNotExist())
        .andExpect(jsonPath("$.content[1].invitationPending").value(true))
        .andExpect(jsonPath("$.content[1].invitationExpiresAt").doesNotExist())
        .andExpect(jsonPath("$.content[2].invitationExpiresAt").exists())
        .andExpect(jsonPath("$.content[2].person.lastName").value("Hernández Luis"))
        .andExpect(jsonPath("$.content[2].roles", hasSize(1)));
  }

  @Test
  void shouldForbidAccountsWithoutAdminRole() throws Exception {
    var id =
        authTokens.createUser(
            "coord@correo.example", "contrasena-de-coord", true, Role.COORDINATOR);
    var coordinator = authTokens.bearer(id, List.of("COORDINATOR"));
    var person = person("Ana", "Martín Rodríguez", LocalDate.of(1990, 5, 2));

    mockMvc
        .perform(get(USERS).header(HttpHeaders.AUTHORIZATION, coordinator))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            post(USERS)
                .header(HttpHeaders.AUTHORIZATION, coordinator)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(person, "ana@correo.example", "MEMBER")))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            post(USERS + "/" + id + "/invitation").header(HttpHeaders.AUTHORIZATION, coordinator))
        .andExpect(status().isForbidden());
    mockMvc.perform(get(USERS)).andExpect(status().isUnauthorized());
  }

  private MockHttpServletRequestBuilder create(long personId, String email, String... roles) {
    return admin(post(USERS))
        .contentType(MediaType.APPLICATION_JSON)
        .content(body(personId, email, roles));
  }

  private static String body(long personId, String email, String... roles) {
    var list = String.join("\",\"", roles);
    return "{\"personId\":"
        + personId
        + ",\"email\":\""
        + email
        + "\",\"roles\":[\""
        + list
        + "\"]}";
  }

  private long createdId(MockHttpServletRequestBuilder request) throws Exception {
    var json =
        mockMvc
            .perform(request)
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return ((Number) JsonPath.read(json, "$.id")).longValue();
  }

  private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, authTokens.admin());
  }

  private long person(String firstName, String lastName, LocalDate birthDate) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, ?, FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName,
        birthDate);
    return jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
  }

  private static String tokenIn(String text) {
    var matcher = LINK.matcher(text);
    assertThat(matcher.find()).as("el email lleva el enlace de la invitación").isTrue();
    return matcher.group(1);
  }

  private List<String> storedInvitations(long userId) {
    return jdbc.queryForList(
        "SELECT token_hash FROM account_tokens WHERE user_id = ? AND type = 'INVITATION'",
        String.class,
        userId);
  }

  private List<String> storedInvitations() {
    return jdbc.queryForList("SELECT token_hash FROM account_tokens", String.class);
  }

  private Instant usedAt(String token) {
    var used =
        jdbc.queryForObject(
            "SELECT used_at FROM account_tokens WHERE token_hash = ?",
            java.sql.Timestamp.class,
            AccountTokenService.hash(token));
    return used == null ? null : used.toInstant();
  }

  private void assertNothingCreated() {
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE person_id IS NOT NULL", Integer.class))
        .isZero();
    assertThat(storedInvitations()).isEmpty();
    assertThat(emailSender.sent()).isEmpty();
  }
}
