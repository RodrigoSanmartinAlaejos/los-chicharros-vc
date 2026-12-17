package com.loschicharros.api.trainings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/** Pasar lista en un entrenamiento (issue #292, H49) y estadísticas de asistencia (#293, H50). */
class AttendanceIT extends AbstractIntegrationTest {

  private static final String TRAININGS = "/api/v1/trainings/";

  @Autowired private JdbcTemplate jdbc;

  private LocalDate today;
  private long season;
  private long team;
  private long otherTeam;
  private long puerto;
  private String coach;
  private String otherCoach;
  private long lucia;
  private long nerea;
  private long irene;
  private long outsider;
  private long matchday;

  @BeforeEach
  void createTeamPlayersAndCoaches() throws Exception {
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
    team = team("Los Chicharros Cadete F.", category);
    otherTeam = team("Los Chicharros Cadete F. B", category);
    puerto =
        id(
            mockMvc.perform(
                admin(post("/api/v1/venues"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"Pabellón del Puerto\",\"address\":\"Calle Mayor, 1\"}")));
    coach = coachOf(team, "Jorge", "jorge@correo.example");
    otherCoach = coachOf(otherTeam, "Ana", "ana@correo.example");
    // Desordenados a propósito: la lista sale por dorsal
    irene = player(team, "Irene", "Pérez", 4);
    lucia = player(team, "Lucía", "Martín", 1);
    nerea = player(team, "Nerea", "Afonso", 3);
    outsider = player(otherTeam, "Sara", "Méndez", 11);
  }

  @Test
  void shouldTakeTodaysAttendanceAndMarkTheTrainingAsTaken() throws Exception {
    var session = session(today, false);

    // Antes de pasarla: la plantilla por dorsal, sin marcar
    mockMvc
        .perform(as(coach, get(TRAININGS + session + "/attendance")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.session.attendanceTaken").value(false))
        .andExpect(jsonPath("$.entries.length()").value(3))
        .andExpect(jsonPath("$.entries[0].shirtNumber").value(1))
        .andExpect(jsonPath("$.entries[1].shirtNumber").value(3))
        .andExpect(jsonPath("$.entries[2].shirtNumber").value(4))
        .andExpect(jsonPath("$.entries[0].person.displayName").value("Lucía M."))
        .andExpect(jsonPath("$.entries[0].present").isEmpty());

    // Cuando: dos presentes y una ausente con motivo
    take(
            coach,
            session,
            "[%s,%s,%s]"
                .formatted(
                    entry(lucia, true, null),
                    entry(nerea, true, null),
                    entry(irene, false, "  Viaje familiar ")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.session.attendanceTaken").value(true))
        .andExpect(jsonPath("$.entries[0].present").value(true))
        .andExpect(jsonPath("$.entries[2].present").value(false))
        .andExpect(jsonPath("$.entries[2].absenceReason").value("Viaje familiar"));

    // Entonces: queda guardada y la sesión sale como «lista pasada»
    mockMvc
        .perform(as(coach, get("/api/v1/teams/" + team + "/trainings").param("from", "" + today)))
        .andExpect(jsonPath("$[?(@.id == %d)].attendanceTaken".formatted(session)).value(true));
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM attendances WHERE session_id = ?", Integer.class, session))
        .isEqualTo(3);
  }

  @Test
  void shouldCorrectYesterdaysAttendanceAndKeepWhenItWasFirstTaken() throws Exception {
    var session = session(today.minusDays(1), false);
    take(
            coach,
            session,
            "[%s,%s]".formatted(entry(lucia, false, "Viaje"), entry(nerea, true, null)))
        .andExpect(status().isOk());
    var first = takenAt(session);

    // Cuando: corrige la ausencia y quita a Nerea de la lista
    take(coach, session, "[%s]".formatted(entry(lucia, true, null)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.entries[0].present").value(true))
        .andExpect(jsonPath("$.entries[0].absenceReason").isEmpty())
        .andExpect(jsonPath("$.entries[1].present").isEmpty());

    // Entonces: se guarda la corrección y no cambia cuándo se pasó por primera vez
    assertThat(
            jdbc.queryForList(
                "SELECT present FROM attendances WHERE session_id = ?", Boolean.class, session))
        .containsExactly(true);
    assertThat(takenAt(session)).isEqualTo(first);
  }

  @Test
  void shouldNotTakeTheAttendanceOfAFutureOrCancelledTraining() throws Exception {
    var nextWeek = session(today.plusWeeks(1), false);
    var cancelled = session(today.minusDays(1), true);
    var body = "[%s]".formatted(entry(lucia, true, null));

    take(coach, nextWeek, body).andExpect(status().isConflict());
    take(coach, cancelled, body).andExpect(status().isConflict());
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM attendances", Integer.class)).isZero();
  }

  @Test
  void shouldRejectAnInvalidList() throws Exception {
    var session = session(today, false);

    take(coach, session, "[]").andExpect(status().isBadRequest());
    take(coach, session, "[%s]".formatted(entry(outsider, true, null)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("[0].personId"));
    take(coach, session, "[%s,%s]".formatted(entry(lucia, true, null), entry(lucia, false, null)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("[1].personId"));
    take(coach, session, "[%s]".formatted(entry(lucia, true, "Viaje")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("[0].absenceReason"));
    take(coach, session, "[%s]".formatted(entry(lucia, false, "x".repeat(101))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("[0].absenceReason"));
    take(coach, session, "[{\"personId\":%d}]".formatted(lucia))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("[0].present"));
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM attendances", Integer.class)).isZero();
  }

  @Test
  void shouldLetOnlyTheCoachOfTheTeamAndTheManagersTakeTheAttendance() throws Exception {
    var session = session(today, false);
    var body = "[%s]".formatted(entry(lucia, true, null));

    mockMvc
        .perform(as(otherCoach, get(TRAININGS + session + "/attendance")))
        .andExpect(status().isForbidden());
    take(otherCoach, session, body).andExpect(status().isForbidden());

    var coordination =
        authTokens.bearer(
            authTokens.createUser("coordinacion@correo.example", null, true, Role.COORDINATOR),
            List.of("COORDINATOR"));
    take(coordination, session, body).andExpect(status().isOk());
    mockMvc
        .perform(as(coordination, get(TRAININGS + "999999/attendance")))
        .andExpect(status().isNotFound());
  }

  @Test
  void shouldCountSeventyPercentAndLeaveCancelledTrainingsOut() throws Exception {
    // Dado: 10 entrenamientos con lista; Lucía viene a 7, Nerea a todos, Irene a ninguno con fila
    for (var day = 10; day >= 1; day--) {
      var session = session(today.minusDays(day), false);
      take(
              coach,
              session,
              "[%s,%s]".formatted(entry(lucia, day > 3, null), entry(nerea, true, null)))
          .andExpect(status().isOk());
    }
    // y uno más con lista que luego se cancela: no cuenta
    var cancelled = session(today, false);
    take(coach, cancelled, "[%s]".formatted(entry(lucia, false, null))).andExpect(status().isOk());
    jdbc.update("UPDATE training_sessions SET cancelled = TRUE WHERE id = ?", cancelled);
    callUp(lucia, "ATTENDING");
    callUp(lucia, "NOT_ATTENDING");
    callUp(nerea, "PENDING");

    mockMvc
        .perform(as(coach, get("/api/v1/teams/" + team + "/stats")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.teamId").value(team))
        .andExpect(jsonPath("$.sessions").value(10))
        .andExpect(jsonPath("$.attendance.counted").value(20))
        .andExpect(jsonPath("$.attendance.attended").value(17))
        .andExpect(jsonPath("$.attendance.rate").value(0.85))
        .andExpect(jsonPath("$.players.length()").value(3))
        .andExpect(jsonPath("$.players[0].shirtNumber").value(1))
        .andExpect(jsonPath("$.players[0].attendance.counted").value(10))
        .andExpect(jsonPath("$.players[0].attendance.attended").value(7))
        .andExpect(jsonPath("$.players[0].attendance.rate").value(0.7))
        .andExpect(jsonPath("$.players[0].callUps").value(2))
        .andExpect(jsonPath("$.players[0].callUpsAccepted").value(1))
        .andExpect(jsonPath("$.players[1].attendance.rate").value(1.0))
        .andExpect(jsonPath("$.players[1].callUps").value(1))
        .andExpect(jsonPath("$.players[1].callUpsAccepted").value(0))
        .andExpect(jsonPath("$.players[2].attendance.counted").value(0))
        .andExpect(jsonPath("$.players[2].attendance.rate").isEmpty());
  }

  @Test
  void shouldShowTheStatsOnlyToTheCoachOfTheTeamAndTheManagers() throws Exception {
    var stats = "/api/v1/teams/" + team + "/stats";
    var treasurer =
        authTokens.bearer(
            authTokens.createUser("tesoreria@correo.example", null, true, Role.TREASURER),
            List.of("TREASURER"));
    var coordination =
        authTokens.bearer(
            authTokens.createUser("coordinacion@correo.example", null, true, Role.COORDINATOR),
            List.of("COORDINATOR"));

    mockMvc.perform(as(treasurer, get(stats))).andExpect(status().isForbidden());
    mockMvc.perform(as(otherCoach, get(stats))).andExpect(status().isForbidden());
    mockMvc
        .perform(as(coordination, get(stats)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sessions").value(0))
        .andExpect(jsonPath("$.attendance.rate").isEmpty());
    mockMvc
        .perform(as(coordination, get("/api/v1/teams/999999/stats")))
        .andExpect(status().isNotFound());
  }

  /** Una convocatoria con este equipo a un partido nuevo, con esa respuesta. */
  private void callUp(long person, String response) {
    if (matchday == 0) {
      jdbc.update(
          "INSERT INTO competitions (season_id, category_id, name, created_at, updated_at)"
              + " SELECT ?, category_id, 'Liga Insular', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)"
              + " FROM teams WHERE id = ?",
          season,
          team);
      jdbc.update(
          "INSERT INTO matchdays (competition_id, number, created_at, updated_at)"
              + " SELECT MAX(id), 1, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6) FROM competitions");
      matchday = jdbc.queryForObject("SELECT MAX(id) FROM matchdays", Long.class);
    }
    jdbc.update(
        "INSERT INTO matches (matchday_id, home_team_id, away_team_id, starts_at, created_at,"
            + " updated_at) VALUES (?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        matchday,
        team,
        otherTeam);
    jdbc.update(
        "INSERT INTO call_ups (match_id, team_id, person_id, response, respond_by, created_at,"
            + " updated_at) SELECT MAX(id), ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6),"
            + " UTC_TIMESTAMP(6) FROM matches",
        team,
        person,
        response);
  }

  private ResultActions take(String token, long session, String body) throws Exception {
    return mockMvc.perform(
        as(token, put(TRAININGS + session + "/attendance"))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private static String entry(long person, boolean present, String reason) {
    return "{\"personId\":%d,\"present\":%s,\"absenceReason\":%s}"
        .formatted(person, present, reason == null ? "null" : "\"" + reason + "\"");
  }

  /** Un entrenamiento suelto ese día a las 00:30 de Canarias (ya empezado si es hoy). */
  private long session(LocalDate day, boolean cancelled) {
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

  private Timestamp takenAt(long session) {
    return jdbc.queryForObject(
        "SELECT attendance_taken_at FROM training_sessions WHERE id = ?", Timestamp.class, session);
  }

  private long player(long team, String firstName, String lastName, int shirt) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, '2010-05-02', FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName);
    var person = jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, shirt_number, created_at,"
            + " updated_at) VALUES (?, ?, 'PLAYER', ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        team,
        person,
        shirt);
    return person;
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

  private String coachOf(long team, String firstName, String email) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES (?, 'Entrenador', '1984-04-02', TRUE, UTC_TIMESTAMP(6),"
            + " UTC_TIMESTAMP(6))",
        firstName);
    var person = jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, created_at, updated_at)"
            + " VALUES (?, ?, 'COACH', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        team,
        person);
    var account = authTokens.createUser(email, null, true, Role.COACH);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", person, account);
    return authTokens.bearer(account, List.of("COACH"));
  }

  private static long id(ResultActions result) throws Exception {
    var body =
        result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, authTokens.admin());
  }

  private static MockHttpServletRequestBuilder as(
      String token, MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, token);
  }
}
