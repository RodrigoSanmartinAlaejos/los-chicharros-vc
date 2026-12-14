package com.loschicharros.api.trainings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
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
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Mover, cancelar o añadir un entrenamiento suelto (issue #291, H48). */
class TrainingSessionIT extends AbstractIntegrationTest {

  private static final String TEAMS = "/api/v1/teams/";
  private static final String SCHEDULES = "/api/v1/training-schedules/";
  private static final String TRAININGS = "/api/v1/trainings/";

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
  void shouldCancelAHolidayTrainingAndReactivateIt() throws Exception {
    var slot = id(addSlot(coach, juvenil, 1, "18:00", 90, puerto));
    var holiday = sessionIds(juvenil).get(0);

    // Cuando: cancela el entrenamiento de un festivo
    patch(coach, holiday, "{\"cancelled\":true}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cancelled").value(true))
        .andExpect(jsonPath("$.fromSchedule").value(false))
        .andExpect(jsonPath("$.scheduleId").doesNotExist());

    // Entonces: cambiar la franja no lo rehace ni lo borra
    mockMvc
        .perform(
            as(coach, put(SCHEDULES + slot))
                .contentType(MediaType.APPLICATION_JSON)
                .content(slot(1, "19:00", 90, puerto)))
        .andExpect(status().isOk());
    assertThat(
            jdbc.queryForObject(
                "SELECT cancelled FROM training_sessions WHERE id = ?", Boolean.class, holiday))
        .isTrue();

    // Y se puede reactivar
    patch(coach, holiday, "{\"cancelled\":false}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cancelled").value(false));
  }

  @Test
  void shouldMoveOnlyThatDayToAnotherVenueAndTime() throws Exception {
    addSlot(coach, juvenil, 1, "18:00", 90, puerto);
    var ids = sessionIds(juvenil);
    var moved = ids.get(0);
    var original = startOf(moved);
    var newStart = original.plus(2, ChronoUnit.HOURS);

    patch(
            coach,
            moved,
            "{\"startsAt\":\"%s\",\"durationMinutes\":60,\"venueId\":%d}"
                .formatted(newStart, anaga))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.startsAt").value(newStart.toString()))
        .andExpect(jsonPath("$.durationMinutes").value(60))
        .andExpect(jsonPath("$.venue.name").value("Pabellón de Anaga"))
        .andExpect(jsonPath("$.fromSchedule").value(false));

    // El resto de lunes sigue igual, en el Pabellón del Puerto y desde el horario
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM training_sessions WHERE team_id = ? AND id <> ?"
                    + " AND (venue_id <> ? OR schedule_id IS NULL OR duration_minutes <> 90)",
                Integer.class,
                juvenil,
                moved,
                puerto))
        .isZero();
  }

  @Test
  void shouldAddALooseTrainingOnFriday() throws Exception {
    var friday =
        ZonedDateTime.of(
                today.plusWeeks(1).with(TemporalAdjusters.next(DayOfWeek.FRIDAY)),
                LocalTime.of(17, 30),
                ClubTime.ZONE)
            .toInstant();

    var id =
        id(
            mockMvc
                .perform(
                    as(coach, post(TEAMS + juvenil + "/trainings"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loose(friday, 90, puerto)))
                .andExpect(header().string(HttpHeaders.LOCATION, containsString(TRAININGS)))
                .andExpect(jsonPath("$.fromSchedule").value(false))
                .andExpect(jsonPath("$.attendanceTaken").value(false)));

    mockMvc
        .perform(as(coach, get(TEAMS + juvenil + "/trainings")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.id == %d)].startsAt".formatted(id)).value(friday.toString()));
  }

  @Test
  void shouldCancelButNotMoveATrainingWithTheAttendanceTaken() throws Exception {
    addSlot(coach, juvenil, 1, "18:00", 90, puerto);
    var taken = sessionIds(juvenil).get(0);
    jdbc.update(
        "UPDATE training_sessions SET attendance_taken_at = UTC_TIMESTAMP(6) WHERE id = ?", taken);

    patch(coach, taken, "{\"venueId\":%d}".formatted(anaga)).andExpect(status().isConflict());
    patch(coach, taken, "{\"cancelled\":true}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cancelled").value(true))
        .andExpect(jsonPath("$.attendanceTaken").value(true));
  }

  @Test
  void shouldRejectAStartInThePastOrOutsideTheSeasonAndAnUnknownVenue() throws Exception {
    addSlot(coach, juvenil, 1, "18:00", 90, puerto);
    var session = sessionIds(juvenil).get(0);

    patch(coach, session, "{\"startsAt\":\"%s\"}".formatted(Instant.now().minusSeconds(3600)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("startsAt"));
    var afterSeason = ZonedDateTime.of(seasonEnd.plusDays(3), LocalTime.NOON, ClubTime.ZONE);
    mockMvc
        .perform(
            as(coach, post(TEAMS + juvenil + "/trainings"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(loose(afterSeason.toInstant(), 90, puerto)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("startsAt"));
    patch(coach, session, "{\"venueId\":999999}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("venueId"));
    patch(coach, session, "{\"durationMinutes\":10}").andExpect(status().isBadRequest());
  }

  @Test
  void shouldLetOnlyTheCoachOfTheTeamAndTheManagersChangeTrainings() throws Exception {
    addSlot(coach, juvenil, 1, "18:00", 90, puerto);
    var session = sessionIds(juvenil).get(0);
    var tomorrow = Instant.now().plus(1, ChronoUnit.DAYS);

    patch(otherCoach, session, "{\"cancelled\":true}").andExpect(status().isForbidden());
    mockMvc
        .perform(
            as(otherCoach, post(TEAMS + juvenil + "/trainings"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(loose(tomorrow, 90, puerto)))
        .andExpect(status().isForbidden());

    var coordination = authTokens.bearer(coordinator(), List.of("COORDINATOR"));
    patch(coordination, session, "{\"cancelled\":true}").andExpect(status().isOk());
    mockMvc
        .perform(
            as(coordination, post(TEAMS + rival + "/trainings"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(loose(tomorrow, 90, puerto)))
        .andExpect(status().isNotFound());
    patch(coordination, 999999L, "{\"cancelled\":true}").andExpect(status().isNotFound());
  }

  private ResultActions patch(String token, long session, String body) throws Exception {
    return mockMvc.perform(
        as(token, MockMvcRequestBuilders.patch(TRAININGS + session))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private static String loose(Instant startsAt, int minutes, long venue) {
    return "{\"startsAt\":\"%s\",\"durationMinutes\":%d,\"venueId\":%d}"
        .formatted(startsAt, minutes, venue);
  }

  private List<Long> sessionIds(long team) {
    return jdbc.queryForList(
        "SELECT id FROM training_sessions WHERE team_id = ? ORDER BY starts_at", Long.class, team);
  }

  private Instant startOf(long session) {
    return jdbc.queryForObject(
            "SELECT starts_at FROM training_sessions WHERE id = ?", Timestamp.class, session)
        .toInstant();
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
