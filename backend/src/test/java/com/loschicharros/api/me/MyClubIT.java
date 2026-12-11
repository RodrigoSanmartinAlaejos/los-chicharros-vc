package com.loschicharros.api.me;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Mis equipos y mis próximos partidos, los míos y los de mis menores (H30, #194). */
class MyClubIT extends AbstractIntegrationTest {

  private static final LocalDate ADULT = LocalDate.of(1985, 3, 14);
  private static final LocalDate CHILD = LocalDate.now().minusYears(12);

  @Autowired private JdbcTemplate jdbc;

  private long season;
  private long rival;
  private long matchday;

  @BeforeEach
  void createActiveSeason() {
    season = season("2026-27", true);
    matchday = matchday(season, "Cadete", "FEMALE");
    rival = team(season, "Cadete", "FEMALE", "Roque Vóley", false);
  }

  @Test
  void shouldShowMyTeamAndItsNextMatches() throws Exception {
    // Dado: una socia que juega con el dorsal 7 en el cadete femenino
    var lucia = person("Lucía", "Marrero Cabrera", ADULT);
    var token = account("lucia@correo.example", lucia, Role.MEMBER);
    var cadete = team(season, "Cadete", "FEMALE", "Los Chicharros V.C.", true);
    membership(cadete, lucia, "PLAYER", 7);
    // seis partidos por jugar, uno aplazado, y otros que no tienen que salir
    for (var day = 1; day <= 6; day++) {
      match(cadete, rival, Instant.now().plus(Duration.ofDays(day)), "SCHEDULED");
    }
    var postponed = match(rival, cadete, Instant.now().plus(Duration.ofHours(1)), "POSTPONED");
    match(cadete, rival, Instant.now().minus(Duration.ofDays(2)), "SCHEDULED");
    match(cadete, rival, Instant.now().plus(Duration.ofDays(9)), "FINISHED");
    match(cadete, rival, Instant.now().plus(Duration.ofDays(9)), "CANCELLED");

    // Cuando y entonces: su equipo, con el dorsal
    mockMvc
        .perform(as(token, get("/api/v1/me/teams")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].team.id").value(cadete))
        .andExpect(jsonPath("$[0].team.category.name").value("Cadete"))
        .andExpect(jsonPath("$[0].person.displayName").value("Lucía M."))
        .andExpect(jsonPath("$[0].type").value("PLAYER"))
        .andExpect(jsonPath("$[0].mine").value(true))
        .andExpect(jsonPath("$[0].shirtNumber").value(7));
    // y sus próximos partidos por fecha: el aplazado primero, sin pasados, jugados ni anulados
    mockMvc
        .perform(as(token, get("/api/v1/me/matches")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(7)))
        .andExpect(jsonPath("$[0].match.id").value(postponed))
        .andExpect(jsonPath("$[0].match.status").value("POSTPONED"))
        .andExpect(jsonPath("$[0].people[*].displayName", contains("Lucía M.")));
    mockMvc
        .perform(as(token, get("/api/v1/me/matches").param("limit", "5")))
        .andExpect(jsonPath("$", hasSize(5)))
        .andExpect(jsonPath("$[4].match.homeTeam.id").value(cadete));
  }

  @Test
  void shouldShowTheTeamsAndMatchesOfMyMinors() throws Exception {
    // Dado: un padre tutor de dos menores que juegan en equipos distintos
    var eduardo = person("Eduardo", "García Linares", ADULT);
    var token = account("eduardo@correo.example", eduardo, Role.MEMBER, Role.GUARDIAN);
    var nerea = person("Nerea", "García Delgado", CHILD);
    var atteneri = person("Atteneri", "García Díaz", CHILD.minusYears(3));
    guardianship(eduardo, nerea);
    guardianship(eduardo, atteneri);
    var infantil = team(season, "Infantil", "FEMALE", "Los Chicharros V.C.", true);
    var juvenil = team(season, "Juvenil", "FEMALE", "Los Chicharros V.C.", true);
    membership(infantil, nerea, "PLAYER", 4);
    membership(juvenil, atteneri, "PLAYER", null);
    var first = match(infantil, rival, Instant.now().plus(Duration.ofDays(1)), "SCHEDULED");
    var second = match(rival, juvenil, Instant.now().plus(Duration.ofDays(2)), "SCHEDULED");
    // un amistoso entre los dos equipos sale una sola vez, con las dos
    var derby = match(infantil, juvenil, Instant.now().plus(Duration.ofDays(3)), "SCHEDULED");

    mockMvc
        .perform(as(token, get("/api/v1/me/teams")))
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[*].person.displayName", contains("Atteneri G.", "Nerea G.")))
        .andExpect(jsonPath("$[*].mine", contains(false, false)))
        .andExpect(jsonPath("$[0].team.category.name").value("Juvenil"))
        .andExpect(jsonPath("$[1].shirtNumber").value(4));
    mockMvc
        .perform(as(token, get("/api/v1/me/matches")))
        .andExpect(jsonPath("$[*].match.id", contains((int) first, (int) second, (int) derby)))
        .andExpect(jsonPath("$[0].people[*].displayName", contains("Nerea G.")))
        .andExpect(jsonPath("$[1].people[*].displayName", contains("Atteneri G.")))
        .andExpect(jsonPath("$[2].people", hasSize(2)));
  }

  @Test
  void shouldShowNothingOutsideTheActiveSeason() throws Exception {
    // Dado: un socio que solo jugó la temporada pasada, aunque quede un partido por jugar
    var past = season("2025-26", false);
    var raul = person("Raúl", "Cabrera Reyes", ADULT);
    var token = account("raul@correo.example", raul, Role.MEMBER);
    var old = team(past, "Juvenil", "MALE", "Los Chicharros V.C.", true);
    var oldRival = team(past, "Juvenil", "MALE", "Anaga Vóley", false);
    membership(old, raul, "COACH", null);
    match(old, oldRival, Instant.now().plus(Duration.ofDays(1)), "SCHEDULED");

    mockMvc.perform(as(token, get("/api/v1/me/teams"))).andExpect(jsonPath("$", hasSize(0)));
    mockMvc.perform(as(token, get("/api/v1/me/matches"))).andExpect(jsonPath("$", hasSize(0)));

    // El administrador inicial no tiene persona: también vacío
    mockMvc
        .perform(get("/api/v1/me/teams").header(HttpHeaders.AUTHORIZATION, authTokens.admin()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void shouldRejectALimitOutOfRangeAndNoSession() throws Exception {
    var token = account("lucia@correo.example", person("Lucía", "Marrero", ADULT), Role.MEMBER);

    for (var limit : List.of("0", "51", "muchos")) {
      mockMvc
          .perform(as(token, get("/api/v1/me/matches").param("limit", limit)))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.errors[0].field").value("limit"));
    }
    mockMvc
        .perform(as(token, get("/api/v1/me/matches").param("limit", "50")))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/v1/me/teams")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/v1/me/matches")).andExpect(status().isUnauthorized());
  }

  private long season(String name, boolean active) {
    var start = Integer.parseInt(name.substring(0, 4));
    jdbc.update(
        "INSERT INTO seasons (name, start_date, end_date, active, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        name,
        LocalDate.of(start, 9, 1),
        LocalDate.of(start + 1, 6, 30),
        active);
    return lastId("seasons");
  }

  private long category(String name, String gender) {
    return jdbc.queryForObject(
        "SELECT id FROM categories WHERE name = ? AND gender = ?", Long.class, name, gender);
  }

  private long team(long seasonId, String category, String gender, String name, boolean ownClub) {
    jdbc.update(
        "INSERT INTO teams (season_id, category_id, name, own_club, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        seasonId,
        category(category, gender),
        name,
        ownClub);
    return lastId("teams");
  }

  private long matchday(long seasonId, String category, String gender) {
    jdbc.update(
        "INSERT INTO competitions (season_id, category_id, name, forfeit_penalty_points,"
            + " created_at, updated_at) VALUES (?, ?, 'Liga Insular', 0, UTC_TIMESTAMP(6),"
            + " UTC_TIMESTAMP(6))",
        seasonId,
        category(category, gender));
    jdbc.update(
        "INSERT INTO matchdays (competition_id, number, created_at, updated_at)"
            + " VALUES (?, 1, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        lastId("competitions"));
    return lastId("matchdays");
  }

  private long match(long home, long away, Instant startsAt, String status) {
    jdbc.update(
        "INSERT INTO matches (matchday_id, home_team_id, away_team_id, starts_at, status,"
            + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        matchday,
        home,
        away,
        Timestamp.from(startsAt),
        status);
    return lastId("matches");
  }

  private void membership(long teamId, long personId, String type, Integer shirtNumber) {
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, shirt_number, created_at,"
            + " updated_at) VALUES (?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        teamId,
        personId,
        type,
        shirtNumber);
  }

  private void guardianship(long guardianId, long minorId) {
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'FATHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        guardianId,
        minorId);
  }

  private long person(String firstName, String lastName, LocalDate birthDate) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, ?, FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName,
        birthDate);
    return lastId("people");
  }

  /** Cabecera {@code Authorization} de una cuenta nueva de esa persona. */
  private String account(String email, long personId, Role... roles) {
    var id = authTokens.createUser(email, null, true, roles);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    return authTokens.bearer(id, List.of(roles).stream().map(Role::name).toList());
  }

  private long lastId(String table) {
    return jdbc.queryForObject("SELECT MAX(id) FROM `" + table + "`", Long.class);
  }

  private static MockHttpServletRequestBuilder as(
      String token, MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, token);
  }
}
