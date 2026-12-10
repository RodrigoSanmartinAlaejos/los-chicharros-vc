package com.loschicharros.api.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.support.AuthTokens;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Pedir y atender el borrado de mis datos (H37, #201, RNF-20): la petición con su plazo de 30 días,
 * la lista del administrador y lo que pasa al atenderla.
 */
class DeletionRequestIT extends AbstractIntegrationTest {

  private static final String ME = "/api/v1/me";
  private static final String REQUEST = ME + "/deletion-request";
  private static final String ADMIN_LIST = "/api/v1/admin/deletion-requests";
  private static final String ANA_EMAIL = "ana@correo.example";

  @Autowired private JdbcTemplate jdbc;

  private long ana;
  private long anaUser;
  private long lucia;
  private String anaToken;
  private String admin;

  @BeforeEach
  void createAGuardianWhoCoachesAndPublishes() {
    // Ana: socia, entrena el Cadete y es madre de Lucía, que juega en él
    var season =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2026-27', '2026-09-01', '2027-06-30', TRUE");
    var categoryId =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE'", Long.class);
    var cadete =
        insert(
            "teams",
            "season_id, category_id, name, own_club",
            season + ", " + categoryId + ", 'Los Chicharros V.C.', TRUE");
    ana = person("Ana", "Martín Rojas", LocalDate.of(1985, 3, 14), "612345678");
    lucia = person("Lucía", "Martín Díaz", LocalDate.now().minusYears(15), null);
    jdbc.update("UPDATE people SET photo_url = 'https://img.example/ana.png' WHERE id = ?", ana);
    membership(cadete, ana, "COACH");
    membership(cadete, lucia, "PLAYER");
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'MOTHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        ana,
        lucia);
    anaUser =
        authTokens.createUser(
            ANA_EMAIL, AuthTokens.PASSWORD, true, Role.MEMBER, Role.COACH, Role.GUARDIAN);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", ana, anaUser);
    anaToken = authTokens.bearer(anaUser, List.of("MEMBER", "COACH", "GUARDIAN"));
    admin = authTokens.admin();

    var adminId = authTokens.adminId();
    announcement(anaUser, "Ana M.", "TEAM", cadete, null, "Entreno el jueves");
    announcement(adminId, "Administración", "PERSON", null, ana, "Para Ana");
    announcement(adminId, "Administración", "PERSON", null, lucia, "Para Lucía");
  }

  @Test
  void shouldCreateTheRequestWithThirtyDaysAndRejectASecondOne() throws Exception {
    var json =
        mockMvc
            .perform(post(REQUEST).header(HttpHeaders.AUTHORIZATION, anaToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.email").value(ANA_EMAIL))
            .andExpect(jsonPath("$.user.fullName").value("Ana Martín Rojas"))
            .andExpect(jsonPath("$.completedAt").value(nullValue()))
            .andReturn()
            .getResponse()
            .getContentAsString();
    var requestedAt = Instant.parse(JsonPath.read(json, "$.requestedAt"));
    var dueAt = Instant.parse(JsonPath.read(json, "$.dueAt"));
    assertThat(Duration.between(requestedAt, dueAt)).isEqualTo(Duration.ofDays(30));

    mockMvc
        .perform(post(REQUEST).header(HttpHeaders.AUTHORIZATION, anaToken))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value(startsWith("Ya pediste")));
    mockMvc
        .perform(get(ME).header(HttpHeaders.AUTHORIZATION, anaToken))
        .andExpect(jsonPath("$.deletionRequestedAt").exists());
  }

  @Test
  void shouldShowThePendingRequestsToTheAdmin() throws Exception {
    var marta =
        authTokens.createUser("marta@correo.example", AuthTokens.PASSWORD, true, Role.MEMBER);
    mockMvc.perform(post(REQUEST).header(HttpHeaders.AUTHORIZATION, anaToken));
    // La de Marta lleva 27 días: vence antes que la de Ana
    jdbc.update(
        "INSERT INTO deletion_requests (user_id, requested_at, due_at) VALUES"
            + " (?, UTC_TIMESTAMP(6) - INTERVAL 27 DAY, UTC_TIMESTAMP(6) + INTERVAL 3 DAY)",
        marta);

    mockMvc
        .perform(get(ADMIN_LIST).header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].user.email", contains("marta@correo.example", ANA_EMAIL)))
        .andExpect(jsonPath("$[0].user.fullName").value(nullValue()));
    mockMvc
        .perform(get("/api/v1/admin/users?search=ana").header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(jsonPath("$.content[0].deletionRequested").value(true));
    mockMvc
        .perform(get(ADMIN_LIST + "?status=otra").header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(status().isBadRequest());
  }

  @Test
  void shouldAnonymizeThePersonAndCloseTheAccountWhenCompleted() throws Exception {
    login(ANA_EMAIL);
    mockMvc.perform(post(REQUEST).header(HttpHeaders.AUTHORIZATION, anaToken));
    var id = jdbc.queryForObject("SELECT id FROM deletion_requests", Long.class);

    mockMvc
        .perform(post(ADMIN_LIST + "/" + id + "/complete").header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedAt").exists())
        .andExpect(jsonPath("$.user.fullName").value("Persona eliminada"));

    var person =
        jdbc.queryForMap(
            "SELECT first_name, last_name, birth_date, phone, photo_url, image_consent,"
                + " deleted_at FROM people WHERE id = ?",
            ana);
    assertThat(person.get("first_name")).isEqualTo("Persona eliminada");
    assertThat(person.get("last_name")).isEqualTo("");
    assertThat(person.get("birth_date")).isNull();
    assertThat(person.get("phone")).isNull();
    assertThat(person.get("photo_url")).isNull();
    assertThat(person.get("image_consent")).isEqualTo(false);
    assertThat(person.get("deleted_at")).as("la fila se queda").isNull();

    var account = jdbc.queryForMap("SELECT email, active FROM users WHERE id = ?", anaUser);
    assertThat(account.get("email")).isEqualTo("borrada-" + anaUser + "@cuenta-borrada.invalid");
    assertThat(account.get("active")).isEqualTo(false);
    assertThat(count("user_roles WHERE user_id = " + anaUser)).isZero();
    assertThat(count("refresh_tokens WHERE user_id = " + anaUser)).isZero();
    assertThat(count("account_tokens WHERE user_id = " + anaUser)).isZero();

    // Su tutela se va, pero Lucía y las plantillas se quedan
    assertThat(count("guardianships")).isZero();
    assertThat(count("people WHERE id = " + lucia + " AND deleted_at IS NULL")).isOne();
    assertThat(count("team_memberships WHERE person_id = " + ana)).isOne();
    // El aviso a Ana se borra; el suyo cambia de firma; el de Lucía no se toca
    assertThat(
            jdbc.queryForList(
                "SELECT CONCAT(title, ' · ', author_name) FROM announcements ORDER BY title",
                String.class))
        .containsExactly("Entreno el jueves · Persona eliminada", "Para Lucía · Administración");

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"email\":\""
                        + ANA_EMAIL
                        + "\",\"password\":\""
                        + AuthTokens.PASSWORD
                        + "\"}"))
        .andExpect(status().isUnauthorized());
    mockMvc
        .perform(post(ADMIN_LIST + "/" + id + "/complete").header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(status().isConflict());
    mockMvc
        .perform(get(ADMIN_LIST).header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(jsonPath("$", hasSize(0)));
    mockMvc
        .perform(get(ADMIN_LIST + "?status=all").header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(jsonPath("$[0].completedAt").exists());
  }

  @Test
  void shouldNotCompleteTheRequestOfTheOnlyActiveAdmin() throws Exception {
    mockMvc
        .perform(post(REQUEST).header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(status().isCreated());
    var id = jdbc.queryForObject("SELECT id FROM deletion_requests", Long.class);

    mockMvc
        .perform(post(ADMIN_LIST + "/" + id + "/complete").header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(status().isConflict());
    assertThat(count("deletion_requests WHERE completed_at IS NULL")).isOne();
    mockMvc
        .perform(post(ADMIN_LIST + "/999999/complete").header(HttpHeaders.AUTHORIZATION, admin))
        .andExpect(status().isNotFound());
  }

  private void login(String email) throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"email\":\"" + email + "\",\"password\":\"" + AuthTokens.PASSWORD + "\"}"))
        .andExpect(status().isOk());
    assertThat(count("refresh_tokens WHERE user_id = " + anaUser)).isOne();
  }

  private int count(String tableAndWhere) {
    return jdbc.queryForObject("SELECT COUNT(*) FROM " + tableAndWhere, Integer.class);
  }

  private void announcement(
      long authorId,
      String authorName,
      String audience,
      Long teamId,
      Long recipientId,
      String title) {
    jdbc.update(
        "INSERT INTO announcements (author_id, author_name, audience, team_id, recipient_id, title,"
            + " body, published_at, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, 'Texto',"
            + " UTC_TIMESTAMP(6), UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        authorId,
        authorName,
        audience,
        teamId,
        recipientId,
        title);
  }

  private void membership(long teamId, long personId, String type) {
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, created_at, updated_at)"
            + " VALUES (?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        teamId,
        personId,
        type);
  }

  private long person(String firstName, String lastName, LocalDate birthDate, String phone) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, phone, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, ?, ?, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName,
        birthDate,
        phone);
    return jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
  }

  private long insert(String table, String columns, String values) {
    jdbc.update(
        "INSERT INTO "
            + table
            + " ("
            + columns
            + ", created_at, updated_at) VALUES ("
            + values
            + ", UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))");
    return jdbc.queryForObject("SELECT MAX(id) FROM " + table, Long.class);
  }
}
