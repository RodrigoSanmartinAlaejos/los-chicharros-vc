package com.loschicharros.api.me;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/**
 * Mis avisos (H35, #199): los del club, los de mis equipos y los de mis menores, y los dirigidos a
 * mí o a ellos. También comprueba H34: un aviso al equipo lo ven sus jugadores, sus entrenadores y
 * los tutores de sus menores.
 */
class MyAnnouncementsIT extends AbstractIntegrationTest {

  private static final LocalDate ADULT = LocalDate.of(1985, 3, 14);
  private static final LocalDate CHILD = LocalDate.now().minusYears(15);
  private static final String URL = "/api/v1/me/announcements";

  @Autowired private JdbcTemplate jdbc;

  private String player;
  private String coach;
  private String guardian;
  private String withoutPerson;

  @BeforeEach
  void publishToTheClubTwoTeamsAndTwoPeople() throws Exception {
    // Cadete: Pablo (adulto), Lucía (menor, hija de Ana) y Marta (entrena). Juvenil: Daniela
    var season =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2026-27', '2026-09-01', '2027-06-30', TRUE");
    var old =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2025-26', '2025-09-01', '2026-06-30', FALSE");
    var cadete = team(season, "Cadete");
    var juvenil = team(season, "Juvenil");
    var lastYear = team(old, "Infantil");
    var pablo = person("Pablo", "Ruiz Mesa", ADULT);
    var lucia = person("Lucía", "Martín Díaz", CHILD);
    var marta = person("Marta", "León Pérez", ADULT);
    var ana = person("Ana", "Martín Rojas", ADULT);
    var daniela = person("Daniela", "García Sosa", CHILD);
    membership(cadete, pablo, "PLAYER");
    membership(cadete, lucia, "PLAYER");
    membership(cadete, marta, "COACH");
    membership(juvenil, daniela, "PLAYER");
    membership(lastYear, lucia, "PLAYER");
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'MOTHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        ana,
        lucia);
    player = account("pablo@correo.example", pablo, Role.MEMBER);
    coach = account("marta@correo.example", marta, Role.MEMBER, Role.COACH);
    guardian = account("ana@correo.example", ana, Role.MEMBER, Role.GUARDIAN);
    withoutPerson = account("sin-persona@correo.example", null, Role.COMMUNICATIONS);

    var coordinator = account("coordinacion@correo.example", null, Role.COORDINATOR);
    publish(coordinator, "\"audience\":\"CLUB\"", "Asamblea");
    publish(coordinator, "\"audience\":\"TEAM\",\"teamId\":" + cadete, "Cadete");
    publish(coordinator, "\"audience\":\"TEAM\",\"teamId\":" + juvenil, "Juvenil");
    publish(coordinator, "\"audience\":\"TEAM\",\"teamId\":" + lastYear, "Infantil del año pasado");
    publish(coordinator, "\"audience\":\"PERSON\",\"recipientId\":" + lucia, "Para Lucía");
    publish(coordinator, "\"audience\":\"PERSON\",\"recipientId\":" + daniela, "Para Daniela");
  }

  @Test
  void shouldShowTheClubAndMyTeamButNotOthers() throws Exception {
    mockMvc
        .perform(get(URL).header(HttpHeaders.AUTHORIZATION, player))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[*].title", contains("Cadete", "Asamblea")))
        .andExpect(jsonPath("$.content[0].forPerson").value(nullValue()))
        .andExpect(jsonPath("$.content[0].author").value("Coordinación"))
        .andExpect(jsonPath("$.totalElements").value(2));
    // Sus entrenadores también
    mockMvc
        .perform(get(URL).header(HttpHeaders.AUTHORIZATION, coach))
        .andExpect(jsonPath("$.content[*].title", contains("Cadete", "Asamblea")));
  }

  @Test
  void shouldShowTheGuardianWhatReachesHerMinorWithItsName() throws Exception {
    mockMvc
        .perform(get(URL).header(HttpHeaders.AUTHORIZATION, guardian))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[*].title", contains("Para Lucía", "Cadete", "Asamblea")))
        .andExpect(jsonPath("$.content[0].forPerson.displayName").value("Lucía M."))
        .andExpect(jsonPath("$.content[1].forPerson.displayName").value("Lucía M."))
        .andExpect(jsonPath("$.content[2].forPerson").value(nullValue()));
  }

  @Test
  void shouldPageFromTheNewest() throws Exception {
    mockMvc
        .perform(get(URL + "?page=1&size=2").header(HttpHeaders.AUTHORIZATION, guardian))
        .andExpect(jsonPath("$.content[*].title", contains("Asamblea")))
        .andExpect(jsonPath("$.page").value(1))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));
  }

  @Test
  void shouldGiveOnlyTheClubToAnAccountWithoutPersonAnd401WithoutSession() throws Exception {
    mockMvc
        .perform(get(URL).header(HttpHeaders.AUTHORIZATION, withoutPerson))
        .andExpect(jsonPath("$.content[*].title", contains("Asamblea")));
    mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
  }

  private void publish(String token, String audience, String title) throws Exception {
    mockMvc
        .perform(
            post("/api/v1/announcements")
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + audience + ",\"title\":\"" + title + "\",\"body\":\"Texto\"}"))
        .andExpect(status().isCreated());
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

  private String account(String email, Long personId, Role... roles) {
    var id = authTokens.createUser(email, null, true, roles);
    if (personId != null) {
      jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    }
    return authTokens.bearer(id, List.of(roles).stream().map(Role::name).toList());
  }
}
