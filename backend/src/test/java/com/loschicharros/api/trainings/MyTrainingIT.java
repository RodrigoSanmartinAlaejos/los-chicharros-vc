package com.loschicharros.api.trainings;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Mis próximos entrenamientos y mi asistencia, y los de mis menores (issue #294, H51). */
class MyTrainingIT extends AbstractIntegrationTest {

  @Autowired private JdbcTemplate jdbc;

  private LocalDate today;
  private long season;
  private long cadete;
  private long otherTeam;
  private long puerto;
  private long lucia;
  private long nerea;
  private long irene;
  private String luciaToken;
  private String motherToken;

  @BeforeEach
  void createTeamsPlayersAndAMother() throws Exception {
    today = ClubTime.dayOf(Instant.now());
    season =
        id(
            mockMvc.perform(
                admin(post("/api/v1/seasons"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"name\":\"2026-27\",\"startDate\":\"%s\",\"endDate\":\"%s\",\"active\":true}"
                            .formatted(today.minusMonths(2), today.plusMonths(2)))));
    var category =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE'", Long.class);
    cadete = team("Los Chicharros Cadete F.", category);
    otherTeam = team("Los Chicharros Cadete F. B", category);
    puerto =
        id(
            mockMvc.perform(
                admin(post("/api/v1/venues"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"Pabellón del Puerto\",\"address\":\"Calle Mayor, 1\"}")));

    // Lucía, adulta con cuenta; Nerea, menor, con su madre Rosa; Irene, otra jugadora
    lucia = player(cadete, "Lucía", "Martín", LocalDate.of(2000, 1, 1));
    nerea = player(cadete, "Nerea", "Afonso", LocalDate.of(2011, 2, 2));
    irene = player(otherTeam, "Irene", "Pérez", LocalDate.of(2011, 3, 3));
    var rosa = person("Rosa", "Ruiz", LocalDate.of(1980, 3, 3));
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'MOTHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        rosa,
        nerea);
    luciaToken = account(lucia, "lucia@correo.example", List.of("MEMBER"), Role.MEMBER);
    motherToken =
        account(rosa, "rosa@correo.example", List.of("MEMBER", "GUARDIAN"), Role.GUARDIAN);
  }

  @Test
  void shouldListTheNextTrainingsOfMyMinorsTeamFromToday() throws Exception {
    session(cadete, today.minusDays(1), false);
    var earlierToday = session(cadete, today, false);
    var tomorrow = session(cadete, today.plusDays(1), true);
    var nextWeek = session(cadete, today.plusWeeks(1), false);
    session(otherTeam, today.plusDays(1), false);

    mine(motherToken, "/api/v1/me/trainings")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(3))
        .andExpect(jsonPath("$[0].session.id").value(earlierToday))
        .andExpect(jsonPath("$[0].team.id").value(cadete))
        .andExpect(jsonPath("$[0].people.length()").value(1))
        .andExpect(jsonPath("$[0].people[0].displayName").value("Nerea A."))
        .andExpect(jsonPath("$[1].session.id").value(tomorrow))
        .andExpect(jsonPath("$[1].session.cancelled").value(true))
        .andExpect(jsonPath("$[2].session.id").value(nextWeek));
    mine(luciaToken, "/api/v1/me/trainings?limit=2")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].people[0].displayName").value("Lucía M."));
    mine(luciaToken, "/api/v1/me/trainings?limit=0").andExpect(status().isBadRequest());
    mine(luciaToken, "/api/v1/me/trainings?limit=51").andExpect(status().isBadRequest());
  }

  @Test
  void shouldShowMyAttendanceAndMyMinorsButNeverOthers() throws Exception {
    for (var day = 3; day >= 2; day--) {
      var session = session(cadete, today.minusDays(day), false);
      present(session, lucia, true);
      present(session, nerea, day == 3);
    }
    // Un entrenamiento con lista que luego se cancela no cuenta
    var cancelled = session(cadete, today.minusDays(1), true);
    present(cancelled, nerea, false);
    present(session(otherTeam, today.minusDays(2), false), irene, false);

    mine(motherToken, "/api/v1/me/attendance")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].person.displayName").value("Nerea A."))
        .andExpect(jsonPath("$[0].mine").value(false))
        .andExpect(jsonPath("$[0].team.id").value(cadete))
        .andExpect(jsonPath("$[0].attendance.counted").value(2))
        .andExpect(jsonPath("$[0].attendance.attended").value(1))
        .andExpect(jsonPath("$[0].attendance.rate").value(0.5));
    mine(luciaToken, "/api/v1/me/attendance")
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].mine").value(true))
        .andExpect(jsonPath("$[0].attendance.rate").value(1.0));
  }

  @Test
  void shouldReturnNothingForAnAccountWithoutPersonAndAskForLogin() throws Exception {
    session(cadete, today.plusDays(1), false);
    mine(authTokens.admin(), "/api/v1/me/trainings").andExpect(jsonPath("$.length()").value(0));
    mine(authTokens.admin(), "/api/v1/me/attendance").andExpect(jsonPath("$.length()").value(0));
    mockMvc.perform(get("/api/v1/me/trainings")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/v1/me/attendance")).andExpect(status().isUnauthorized());
  }

  private ResultActions mine(String token, String url) throws Exception {
    return mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, token));
  }

  private void present(long session, long person, boolean present) {
    jdbc.update(
        "INSERT INTO attendances (session_id, person_id, present, created_at, updated_at)"
            + " VALUES (?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        session,
        person,
        present);
    jdbc.update(
        "UPDATE training_sessions SET attendance_taken_at = UTC_TIMESTAMP(6) WHERE id = ?",
        session);
  }

  /** Un entrenamiento suelto ese día a las 00:30 de Canarias (ya empezado si es hoy). */
  private long session(long team, LocalDate day, boolean cancelled) {
    var start = ZonedDateTime.of(day, LocalTime.of(0, 30), ClubTime.ZONE).toInstant();
    jdbc.update(
        "INSERT INTO training_sessions (team_id, venue_id, starts_at, duration_minutes, cancelled,"
            + " created_at, updated_at) VALUES (?, ?, ?, 90, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        team,
        puerto,
        Timestamp.from(start),
        cancelled);
    return jdbc.queryForObject("SELECT MAX(id) FROM training_sessions", Long.class);
  }

  private long player(long team, String firstName, String lastName, LocalDate birthDate) {
    var person = person(firstName, lastName, birthDate);
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, created_at, updated_at)"
            + " VALUES (?, ?, 'PLAYER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        team,
        person);
    return person;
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

  private String account(long person, String email, List<String> roles, Role role) {
    var account = authTokens.createUser(email, null, true, role);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", person, account);
    return authTokens.bearer(account, roles);
  }

  private long team(String name, long category) throws Exception {
    return id(
        mockMvc.perform(
            admin(post("/api/v1/teams"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"seasonId\":%d,\"categoryId\":%d,\"name\":\"%s\",\"ownClub\":true}"
                        .formatted(season, category, name))));
  }

  private static long id(ResultActions result) throws Exception {
    var body =
        result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, authTokens.admin());
  }
}
