package com.loschicharros.api.announcements;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Publicar avisos (H34, #198): quién puede a qué destinatario, la firma, la lista de cada uno,
 * borrar y a quién se puede buscar. Que lo vean jugadores, tutores y entrenadores es H35.
 */
class AnnouncementIT extends AbstractIntegrationTest {

  private static final LocalDate ADULT = LocalDate.of(1985, 3, 14);
  private static final LocalDate CHILD = LocalDate.now().minusYears(15);

  @Autowired private JdbcTemplate jdbc;

  private long cadete;
  private long juvenil;
  private long lucia;
  private long daniela;
  private String coach;
  private String coordinator;
  private String communications;
  private String treasurer;
  private String admin;

  @BeforeEach
  void createTeamsAndAccounts() {
    // Marta entrena el cadete, con Lucía; Daniela juega en el juvenil, que no entrena
    var season =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2026-27', '2026-09-01', '2027-06-30', TRUE");
    cadete = team(season, "Cadete");
    juvenil = team(season, "Juvenil");
    var marta = person("Marta", "León Pérez", ADULT);
    lucia = person("Lucía", "Martín Díaz", CHILD);
    daniela = person("Daniela", "García Sosa", CHILD);
    membership(cadete, lucia, "PLAYER");
    membership(cadete, marta, "COACH");
    membership(juvenil, daniela, "PLAYER");
    coach = account("marta@correo.example", marta, Role.MEMBER, Role.COACH);
    coordinator = account("coordinacion@correo.example", null, Role.COORDINATOR);
    communications = account("comunicacion@correo.example", null, Role.COMMUNICATIONS);
    treasurer = account("tesoreria@correo.example", null, Role.TREASURER);
    admin = account("admin2@correo.example", null, Role.ADMIN);
  }

  @Test
  void shouldLetTheCoachAnnounceOnlyToHisTeamAndItsPeople() throws Exception {
    publish(coach, team(cadete))
        .andExpect(status().isCreated())
        .andExpect(
            header().string(HttpHeaders.LOCATION, endsWith("/api/v1/announcements/" + lastId())))
        .andExpect(jsonPath("$.audience").value("TEAM"))
        .andExpect(jsonPath("$.team.id").value(cadete))
        .andExpect(jsonPath("$.recipient").isEmpty())
        .andExpect(jsonPath("$.title").value("Entreno el sábado"))
        .andExpect(jsonPath("$.author").value("Marta L."))
        .andExpect(jsonPath("$.publishedAt").isNotEmpty());
    publish(coach, person(lucia))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.recipient.displayName").value("Lucía M."))
        .andExpect(jsonPath("$.author").value("Marta L."));

    // Ni al club, ni a un equipo que no entrena, ni a quien no es de sus equipos
    publish(coach, club()).andExpect(status().isForbidden());
    publish(coach, team(juvenil)).andExpect(status().isForbidden());
    publish(coach, person(daniela)).andExpect(status().isForbidden());
    assertThat(count()).isEqualTo(2);
  }

  @Test
  void shouldFollowThePermissionMatrixAndSignWithTheArea() throws Exception {
    publish(communications, club())
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.author").value("Comunicación"));
    publish(communications, team(cadete)).andExpect(status().isForbidden());
    publish(communications, person(lucia)).andExpect(status().isForbidden());

    publish(treasurer, person(daniela))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.author").value("Tesorería"));
    publish(treasurer, club()).andExpect(status().isForbidden());
    publish(treasurer, team(cadete)).andExpect(status().isForbidden());

    publish(coordinator, team(juvenil))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.author").value("Coordinación"));
    publish(admin, person(lucia))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.author").value("Administración"));
  }

  @Test
  void shouldRejectAWrongRecipient() throws Exception {
    publish(coordinator, "{\"audience\":\"TEAM\",\"title\":\"T\",\"body\":\"B\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("teamId"));
    publish(
            coordinator,
            "{\"audience\":\"CLUB\",\"recipientId\":" + lucia + ",\"title\":\"T\",\"body\":\"B\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("recipientId"));
    publish(coordinator, team(999999))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("teamId"));
    jdbc.update("UPDATE people SET deleted_at = UTC_TIMESTAMP(6) WHERE id = ?", daniela);
    publish(coordinator, person(daniela))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("recipientId"));
    publish(coordinator, "{\"audience\":\"CLUB\",\"title\":\" \",\"body\":\"B\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("title"));
    assertThat(count()).isZero();
  }

  @Test
  void shouldListMineOrAllForTheCoordination() throws Exception {
    publish(coach, team(cadete)).andExpect(status().isCreated());
    publish(communications, club()).andExpect(status().isCreated());
    publish(coordinator, team(juvenil)).andExpect(status().isCreated());

    mockMvc
        .perform(as(coach, get("/api/v1/announcements")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[*].author", contains("Marta L.")))
        .andExpect(jsonPath("$.totalElements").value(1));
    mockMvc
        .perform(as(coordinator, get("/api/v1/announcements")))
        .andExpect(
            jsonPath("$.content[*].author", contains("Coordinación", "Comunicación", "Marta L.")));
    mockMvc
        .perform(as(coordinator, get("/api/v1/announcements?audience=TEAM&teamId=" + cadete)))
        .andExpect(jsonPath("$.content[*].author", contains("Marta L.")));
  }

  @Test
  void shouldDeleteOnlyMineUnlessCoordination() throws Exception {
    publish(coach, team(cadete)).andExpect(status().isCreated());
    var coachs = lastId();
    publish(treasurer, person(lucia)).andExpect(status().isCreated());
    var treasurers = lastId();

    mockMvc
        .perform(as(treasurer, delete("/api/v1/announcements/" + coachs)))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(as(treasurer, delete("/api/v1/announcements/" + treasurers)))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(as(coordinator, delete("/api/v1/announcements/" + coachs)))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(as(coordinator, delete("/api/v1/announcements/" + coachs)))
        .andExpect(status().isNotFound());
    assertThat(count()).isZero();
  }

  @Test
  void shouldFindRecipientsWithoutPrivateData() throws Exception {
    mockMvc
        .perform(as(treasurer, get("/api/v1/announcements/recipients?search=garcia")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id").value(daniela))
        .andExpect(jsonPath("$[0].fullName").value("Daniela García Sosa"))
        .andExpect(jsonPath("$[0].phone").doesNotExist());
    // El entrenador, solo a la gente de sus equipos
    mockMvc
        .perform(as(coach, get("/api/v1/announcements/recipients")))
        .andExpect(jsonPath("$[*].fullName", contains("Lucía Martín Díaz", "Marta León Pérez")));
    mockMvc
        .perform(as(communications, get("/api/v1/announcements/recipients")))
        .andExpect(status().isForbidden());
  }

  @Test
  void shouldDeleteTheTeamAnnouncementsWithTheTeam() throws Exception {
    publish(coordinator, team(juvenil)).andExpect(status().isCreated());
    jdbc.update("DELETE FROM team_memberships WHERE team_id = ?", juvenil);

    mockMvc
        .perform(as(coordinator, delete("/api/v1/teams/" + juvenil)))
        .andExpect(status().isNoContent());
    assertThat(count()).isZero();
  }

  private ResultActions publish(String token, String body) throws Exception {
    return mockMvc.perform(
        as(token, post("/api/v1/announcements"))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private static String club() {
    return "{\"audience\":\"CLUB\",\"title\":\"Asamblea\",\"body\":\"El jueves a las 19:00.\"}";
  }

  private static String team(long teamId) {
    return "{\"audience\":\"TEAM\",\"teamId\":"
        + teamId
        + ",\"title\":\"Entreno el sábado\",\"body\":\"A las 10:00 en el pabellón.\"}";
  }

  private static String person(long personId) {
    return "{\"audience\":\"PERSON\",\"recipientId\":"
        + personId
        + ",\"title\":\"Cuota\",\"body\":\"Queda pendiente la cuota de diciembre.\"}";
  }

  private long lastId() {
    return jdbc.queryForObject("SELECT MAX(id) FROM announcements", Long.class);
  }

  private long count() {
    return jdbc.queryForObject("SELECT COUNT(*) FROM announcements", Long.class);
  }

  private long team(long seasonId, String category) {
    var categoryId =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = ? AND gender = 'FEMALE'", Long.class, category);
    return insert(
        "teams",
        "season_id, category_id, name, own_club",
        seasonId + ", " + categoryId + ", 'Los Chicharros V.C.', TRUE");
  }

  private void membership(long teamId, long personId, String type) {
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, created_at, updated_at)"
            + " VALUES (?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        teamId,
        personId,
        type);
  }

  private long person(String firstName, String lastName, LocalDate birthDate) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, ?, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName,
        birthDate);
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

  /** Cabecera {@code Authorization} de una cuenta nueva, con persona o sin ella. */
  private String account(String email, Long personId, Role... roles) {
    var id = authTokens.createUser(email, null, true, roles);
    if (personId != null) {
      jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    }
    return authTokens.bearer(id, List.of(roles).stream().map(Role::name).toList());
  }

  private static MockHttpServletRequestBuilder as(
      String token, MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, token);
  }
}
