package com.loschicharros.api.trainings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Horario semanal de entrenamientos (issue #290, H47): franjas, sesiones, permisos y RNF-52. */
class TrainingScheduleIT extends AbstractIntegrationTest {

  private static final String TEAMS = "/api/v1/teams/";
  private static final String SCHEDULES = "/api/v1/training-schedules/";

  @Autowired private JdbcTemplate jdbc;

  private LocalDate today;
  private LocalDate seasonEnd;
  private long season;
  private long juvenil;
  private long cadete;
  private long rival;
  private long puerto;
  private long anaga;
  private String coach;
  private String otherCoach;

  @BeforeEach
  void createSeasonTeamsAndVenues() throws Exception {
    // Temporada alrededor de hoy, para que el horario genere sesiones
    today = ClubTime.dayOf(Instant.now());
    seasonEnd = today.plusWeeks(10);
    season =
        id(
            mockMvc.perform(
                admin(post("/api/v1/seasons"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"name\":\"2026-27\",\"startDate\":\"%s\",\"endDate\":\"%s\",\"active\":true}"
                            .formatted(today.minusMonths(2), seasonEnd))));
    var category =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE'", Long.class);
    juvenil = team("Los Chicharros Juvenil M.", category, true);
    cadete = team("Los Chicharros Cadete M.", category, true);
    rival = team("Roque Vóley", category, false);
    puerto = venue("Pabellón del Puerto");
    anaga = venue("Pabellón de Anaga");
    coach = coachOf(juvenil, "Jorge", "jorge@correo.example");
    otherCoach = coachOf(cadete, "Ana", "ana@correo.example");
  }

  @Test
  void shouldGenerateTheTrainingsOfMondaysAndWednesdaysUntilTheEndOfTheSeason() throws Exception {
    // Dado: el juvenil entrena lunes y miércoles de 18:00 a 19:30 en el Pabellón del Puerto
    addSlot(coach, juvenil, 1, "18:00", 90, puerto)
        .andExpect(status().isCreated())
        .andExpect(
            header().string(HttpHeaders.LOCATION, org.hamcrest.Matchers.containsString(SCHEDULES)))
        .andExpect(jsonPath("$.teamId").value(juvenil))
        .andExpect(jsonPath("$.dayOfWeek").value(1))
        .andExpect(jsonPath("$.startTime").value("18:00"))
        .andExpect(jsonPath("$.durationMinutes").value(90))
        .andExpect(jsonPath("$.venue.name").value("Pabellón del Puerto"));
    addSlot(coach, juvenil, 3, "18:00", 90, puerto).andExpect(status().isCreated());

    // Entonces: están todos los lunes y miércoles hasta el final de la temporada, a las 18:00
    var expected = expectedStarts(List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), "18:00");
    assertThat(startsOf(juvenil)).containsExactlyElementsOf(expected);
    mockMvc
        .perform(as(coach, get(TEAMS + juvenil + "/trainings")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(expected.size())))
        .andExpect(jsonPath("$[0].startsAt").value(expected.get(0).toString()))
        .andExpect(jsonPath("$[0].durationMinutes").value(90))
        .andExpect(jsonPath("$[0].fromSchedule").value(true))
        .andExpect(jsonPath("$[0].cancelled").value(false))
        .andExpect(jsonPath("$[0].attendanceTaken").value(false));
    mockMvc
        .perform(as(coach, get(TEAMS + juvenil + "/training-schedules")))
        .andExpect(jsonPath("$[*].dayOfWeek", org.hamcrest.Matchers.contains(1, 3)));
  }

  @Test
  void shouldMoveTheFutureWednesdaysToThursdaysAndKeepThePastOnes() throws Exception {
    var wednesday = slotId(addSlot(coach, juvenil, 3, "18:00", 90, puerto));
    // Un miércoles ya pasado y uno futuro con la lista ya pasada (H49) no se tocan
    var past = Instant.now().minus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
    session(wednesday, past, null);
    var future = startsOf(juvenil).get(1);
    jdbc.update(
        "UPDATE training_sessions SET attendance_taken_at = UTC_TIMESTAMP(6) WHERE starts_at = ?",
        Timestamp.from(future));

    // Cuando: cambia el miércoles por el jueves
    mockMvc
        .perform(
            as(coach, put(SCHEDULES + wednesday))
                .contentType(MediaType.APPLICATION_JSON)
                .content(slot(4, "18:00", 90, puerto)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.dayOfWeek").value(4));

    // Entonces: los jueves futuros, más el miércoles pasado y el que tiene la lista pasada
    var starts = startsOf(juvenil);
    assertThat(starts).contains(past, future);
    assertThat(starts)
        .filteredOn(start -> start.isAfter(Instant.now()) && !start.equals(future))
        .containsExactlyElementsOf(expectedStarts(List.of(DayOfWeek.THURSDAY), "18:00"));
  }

  @Test
  void shouldRemoveAFutureSlotAndLeaveThePastTrainingsAsLoose() throws Exception {
    var monday = slotId(addSlot(coach, juvenil, 1, "18:00", 90, puerto));
    var past = Instant.now().minus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
    session(monday, past, null);

    mockMvc.perform(as(coach, delete(SCHEDULES + monday))).andExpect(status().isNoContent());

    assertThat(startsOf(juvenil)).containsExactly(past);
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM training_sessions WHERE schedule_id IS NULL", Integer.class))
        .isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM training_schedules", Integer.class))
        .isZero();
  }

  @Test
  void shouldChangeTheVenueAndTimeOfTheFutureTrainings() throws Exception {
    var monday = slotId(addSlot(coach, juvenil, 1, "18:00", 90, puerto));

    mockMvc
        .perform(
            as(authTokens.admin(), put(SCHEDULES + monday))
                .contentType(MediaType.APPLICATION_JSON)
                .content(slot(1, "19:30", 60, anaga)))
        .andExpect(status().isOk());

    assertThat(startsOf(juvenil))
        .containsExactlyElementsOf(expectedStarts(List.of(DayOfWeek.MONDAY), "19:30"));
    assertThat(jdbc.queryForList("SELECT DISTINCT venue_id FROM training_sessions", Long.class))
        .containsExactly(anaga);
  }

  @Test
  void shouldNotLetTheCoachOfAnotherTeamChangeTheSchedule() throws Exception {
    var monday = slotId(addSlot(coach, juvenil, 1, "18:00", 90, puerto));

    addSlot(otherCoach, juvenil, 2, "18:00", 90, puerto).andExpect(status().isForbidden());
    mockMvc
        .perform(
            as(otherCoach, put(SCHEDULES + monday))
                .contentType(MediaType.APPLICATION_JSON)
                .content(slot(2, "18:00", 90, puerto)))
        .andExpect(status().isForbidden());
    mockMvc.perform(as(otherCoach, delete(SCHEDULES + monday))).andExpect(status().isForbidden());
    mockMvc
        .perform(as(otherCoach, get(TEAMS + juvenil + "/trainings")))
        .andExpect(status().isForbidden());
    // La coordinación sí puede con cualquier equipo
    addSlot(authTokens.bearer(coordinator(), List.of("COORDINATOR")), cadete, 2, "17:00", 60, anaga)
        .andExpect(status().isCreated());
  }

  @Test
  void shouldLetTwoTeamsShareTheVenueAtTheSameTime() throws Exception {
    addSlot(coach, juvenil, 1, "18:00", 90, puerto).andExpect(status().isCreated());
    addSlot(otherCoach, cadete, 1, "18:00", 90, puerto).andExpect(status().isCreated());

    assertThat(startsOf(cadete)).isEqualTo(startsOf(juvenil));
  }

  @Test
  void shouldRejectAnInvalidSlotARivalTeamAndAnUnknownVenue() throws Exception {
    addSlot(coach, juvenil, 8, "18:00", 90, puerto).andExpect(status().isBadRequest());
    addSlot(coach, juvenil, 1, "25:00", 90, puerto).andExpect(status().isBadRequest());
    addSlot(coach, juvenil, 1, "18:00", 10, puerto).andExpect(status().isBadRequest());
    addSlot(coach, juvenil, 1, "18:00", 90, 999_999)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("venueId"));
    addSlot(authTokens.admin(), rival, 1, "18:00", 90, puerto).andExpect(status().isNotFound());
    mockMvc
        .perform(
            as(authTokens.admin(), put(SCHEDULES + 999_999))
                .contentType(MediaType.APPLICATION_JSON)
                .content(slot(1, "18:00", 90, puerto)))
        .andExpect(status().isNotFound());
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM training_sessions", Integer.class))
        .isZero();
  }

  @Test
  void shouldFilterTheTrainingsBetweenTwoDays() throws Exception {
    addSlot(coach, juvenil, 1, "18:00", 90, puerto);
    addSlot(coach, juvenil, 3, "18:00", 90, puerto);
    var from = today.plusWeeks(2);
    var to = from.plusDays(6);

    mockMvc
        .perform(
            as(coach, get(TEAMS + juvenil + "/trainings"))
                .param("from", from.toString())
                .param("to", to.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)));
    mockMvc
        .perform(
            as(coach, get(TEAMS + juvenil + "/trainings"))
                .param("from", to.toString())
                .param("to", from.toString()))
        .andExpect(status().isBadRequest());
  }

  /** Los inicios de cada día de la semana, a esa hora de Canarias, desde ahora hasta el final. */
  private List<Instant> expectedStarts(List<DayOfWeek> days, String time) {
    var now = Instant.now();
    return today
        .datesUntil(seasonEnd.plusDays(1))
        .filter(date -> days.contains(date.getDayOfWeek()))
        .map(date -> ZonedDateTime.of(date, LocalTime.parse(time), ClubTime.ZONE).toInstant())
        .filter(start -> start.isAfter(now))
        .toList();
  }

  private List<Instant> startsOf(long team) {
    return jdbc
        .queryForList(
            "SELECT starts_at FROM training_sessions WHERE team_id = ? ORDER BY starts_at",
            Timestamp.class,
            team)
        .stream()
        .map(Timestamp::toInstant)
        .toList();
  }

  private void session(long schedule, Instant startsAt, Instant attendanceTakenAt) {
    jdbc.update(
        "INSERT INTO training_sessions (team_id, schedule_id, venue_id, starts_at,"
            + " duration_minutes, cancelled, attendance_taken_at, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, 90, FALSE, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        juvenil,
        schedule,
        puerto,
        Timestamp.from(startsAt),
        attendanceTakenAt == null ? null : Timestamp.from(attendanceTakenAt));
  }

  private ResultActions addSlot(
      String token, long team, int day, String time, int minutes, long venue) throws Exception {
    return mockMvc.perform(
        as(token, post(TEAMS + team + "/training-schedules"))
            .contentType(MediaType.APPLICATION_JSON)
            .content(slot(day, time, minutes, venue)));
  }

  private static String slot(int day, String time, int minutes, long venue) {
    return "{\"dayOfWeek\":%d,\"startTime\":\"%s\",\"durationMinutes\":%d,\"venueId\":%d}"
        .formatted(day, time, minutes, venue);
  }

  private static long slotId(ResultActions result) throws Exception {
    return id(result);
  }

  private long venue(String name) throws Exception {
    return id(
        mockMvc.perform(
            admin(post("/api/v1/venues"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"%s\",\"address\":\"Calle Mayor, 1\"}".formatted(name))));
  }

  private long team(String name, long category, boolean ownClub) throws Exception {
    return id(
        mockMvc.perform(
            admin(post("/api/v1/teams"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"seasonId\":%d,\"categoryId\":%d,\"name\":\"%s\",\"ownClub\":%s}"
                        .formatted(season, category, name, ownClub))));
  }

  private long coordinator() {
    return authTokens.createUser("coordinacion@correo.example", null, true, Role.COORDINATOR);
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
