package com.loschicharros.api.matches;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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

/** Resultado set a set (issue #281, H38): validación, permisos, clasificación e historial. */
class MatchResultIT extends AbstractIntegrationTest {

  private static final String MATCHES = "/api/v1/matches";
  private static final String PLAYED = "2026-10-03T09:30:00Z";
  private static final String THREE_ONE = sets("25-20", "23-25", "25-18", "25-22");

  @Autowired private JdbcTemplate jdbc;

  private long season;
  private long cadeteFemenina;
  private long liga;
  private long jornada1;
  private long jornada2;
  private long chicharros;
  private long roque;
  private long anaga;
  private String coach;

  @BeforeEach
  void createCompetitionTeamsAndCoach() throws Exception {
    season =
        id(
            mockMvc.perform(
                admin(post("/api/v1/seasons"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"name\":\"2026-27\",\"startDate\":\"2026-09-01\","
                            + "\"endDate\":\"2027-06-30\",\"active\":true}")));
    cadeteFemenina =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE'", Long.class);
    liga =
        id(
            mockMvc.perform(
                admin(post("/api/v1/competitions"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"seasonId\":%d,\"categoryId\":%d,\"name\":\"Liga Insular\"}"
                            .formatted(season, cadeteFemenina))));
    jornada1 = matchday(1);
    jornada2 = matchday(2);
    chicharros = team("Los Chicharros V.C.", true);
    roque = team("Roque Vóley", false);
    anaga = team("Anaga Vóley", false);

    // Jorge entrena el equipo del club
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES ('Jorge', 'Suárez Mesa', ?, TRUE, UTC_TIMESTAMP(6),"
            + " UTC_TIMESTAMP(6))",
        LocalDate.of(1984, 4, 2));
    var jorge = jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, created_at, updated_at)"
            + " VALUES (?, ?, 'COACH', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        chicharros,
        jorge);
    var account = authTokens.createUser("jorge@correo.example", null, true, Role.COACH);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", jorge, account);
    coach = authTokens.bearer(account, List.of("COACH"));
  }

  @Test
  void shouldFinishMatchWithItsSetsWhenTheCoachEntersThem() throws Exception {
    // Dado: el partido del equipo de Jorge ya ha empezado
    var match = create(jornada1, chicharros, roque, PLAYED);

    // Cuando: introduce 25-20, 23-25, 25-18 y 25-22
    result(coach, match, THREE_ONE)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("FINISHED"))
        .andExpect(jsonPath("$.homeSets").value(3))
        .andExpect(jsonPath("$.awaySets").value(1))
        .andExpect(jsonPath("$.sets", hasSize(4)))
        .andExpect(jsonPath("$.sets[1].homePoints").value(23))
        .andExpect(jsonPath("$.sets[1].awayPoints").value(25))
        .andExpect(jsonPath("$.forfeitedTeamId").isEmpty());

    // Entonces: sale así en el calendario y en la página del equipo, sin sesión
    mockMvc
        .perform(get(MATCHES).param("teamId", String.valueOf(chicharros)))
        .andExpect(jsonPath("$.content[0].homeSets").value(3))
        .andExpect(jsonPath("$.content[0].sets[*].homePoints", contains(25, 23, 25, 25)));

    // La clasificación ya cuenta los puntos de juego
    mockMvc
        .perform(get("/api/v1/competitions/" + liga + "/standings"))
        .andExpect(jsonPath("$[0].team.name").value("Los Chicharros V.C."))
        .andExpect(jsonPath("$[0].points").value(3))
        .andExpect(jsonPath("$[0].gamePointsWon").value(98))
        .andExpect(jsonPath("$[0].gamePointsLost").value(85));

    // Y el historial lo anota, con Jorge como autor y sin valor anterior
    var row =
        jdbc.queryForMap(
            "SELECT entity_type, entity_id, action, old_value, CAST(new_value AS CHAR) AS new_value,"
                + " changed_by FROM audit_log");
    assertThat(row)
        .containsEntry("entity_type", "MATCH")
        .containsEntry("action", "RESULT_ENTERED")
        .containsEntry("old_value", null);
    assertThat(((Number) row.get("entity_id")).longValue()).isEqualTo(match);
    var newValue = (String) row.get("new_value");
    assertThat((String) JsonPath.read(newValue, "$.status")).isEqualTo("FINISHED");
    assertThat((Integer) JsonPath.read(newValue, "$.homeSets")).isEqualTo(3);
    assertThat((List<Integer>) JsonPath.read(newValue, "$.sets[*].awayPoints"))
        .containsExactly(20, 25, 18, 22);
  }

  @Test
  void shouldRejectImpossibleSetsWithoutSavingAnything() throws Exception {
    var match = create(jornada1, chicharros, roque, PLAYED);

    result(coach, match, sets("25-20", "23-25", "25-24", "25-22"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sets[2]"))
        .andExpect(
            jsonPath("$.errors[0].message").value("Un set se gana con 2 puntos de ventaja."));
    result(coach, match, sets("26-20", "25-20", "25-20"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sets[0]"));
    result(coach, match, sets("25-20", "20-25", "25-20", "20-25", "25-20"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sets[4]"));
    // Con el marcador ya en 3 no caben más sets
    result(coach, match, sets("25-20", "25-20", "25-20", "25-20"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sets[3]"))
        .andExpect(
            jsonPath("$.errors[0].message").value("El partido ya estaba decidido: sobra este set"));
    // Sin sets, o con un marcador que no coincide
    result(coach, match, "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sets"));
    result(coach, match, THREE_ONE.replace("{\"sets\"", "{\"homeSets\":3,\"awaySets\":0,\"sets\""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("homeSets"));

    mockMvc
        .perform(get(MATCHES + "/" + match))
        .andExpect(jsonPath("$.status").value("SCHEDULED"))
        .andExpect(jsonPath("$.sets", hasSize(0)));
    countRows(0, 0);
  }

  @Test
  void shouldNotLetTheCoachChangeAResultOrEnterOneOfAnotherTeam() throws Exception {
    var match = create(jornada1, chicharros, roque, PLAYED);
    result(coach, match, THREE_ONE).andExpect(status().isOk());

    // Ya introducido: el entrenador recibe 403 (la web le dice que solo la coordinación lo
    // corrige) y el coordinador 409 hasta H40
    result(coach, match, sets("25-20", "25-20", "25-20")).andExpect(status().isForbidden());
    result(authTokens.admin(), match, sets("25-20", "25-20", "25-20"))
        .andExpect(status().isConflict());

    // Partido de otros equipos: 403
    var other = create(jornada2, roque, anaga, PLAYED);
    result(coach, other, THREE_ONE).andExpect(status().isForbidden());
    result(null, other, THREE_ONE).andExpect(status().isUnauthorized());
    countRows(4, 1);
  }

  @Test
  void shouldOnlyAcceptResultsOfMatchesThatHaveStartedAndAreNotPostponed() throws Exception {
    var future = create(jornada1, chicharros, roque, "2027-05-15T10:00:00Z");
    result(authTokens.admin(), future, THREE_ONE)
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.errors[0].message")
                .value("El partido todavía no ha empezado: no puede tener resultado"));

    var postponed = create(jornada2, chicharros, anaga, PLAYED);
    mockMvc
        .perform(
            admin(patch(MATCHES + "/" + postponed))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"POSTPONED\"}"))
        .andExpect(status().isOk());
    result(coach, postponed, THREE_ONE).andExpect(status().isConflict());
    result(authTokens.admin(), 999999, THREE_ONE).andExpect(status().isNotFound());
  }

  @Test
  void shouldLoseTheSetsAndRecordItWhenAFinishedMatchIsPostponed() throws Exception {
    var match = create(jornada1, chicharros, roque, PLAYED);
    result(coach, match, THREE_ONE).andExpect(status().isOk());

    mockMvc
        .perform(
            admin(patch(MATCHES + "/" + match))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"POSTPONED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("POSTPONED"))
        .andExpect(jsonPath("$.homeSets").isEmpty())
        .andExpect(jsonPath("$.sets", hasSize(0)));
    countRows(0, 2);
    var row =
        jdbc.queryForMap(
            "SELECT CAST(old_value AS CHAR) AS old_value, CAST(new_value AS CHAR) AS new_value"
                + " FROM audit_log WHERE action = 'RESULT_CORRECTED'");
    assertThat((Integer) JsonPath.read((String) row.get("old_value"), "$.awaySets")).isEqualTo(1);
    assertThat((String) JsonPath.read((String) row.get("new_value"), "$.status"))
        .isEqualTo("POSTPONED");
    mockMvc
        .perform(get("/api/v1/competitions/" + liga + "/standings"))
        .andExpect(jsonPath("$[*].points", contains(0, 0)));

    // Aplazado no admite resultado hasta que se vuelva a programar
    result(authTokens.admin(), match, "{}").andExpect(status().isConflict());
  }

  @Test
  void shouldFinishAMatchBetweenRivalsWithOnlyTheScore() throws Exception {
    // Dado: un partido entre dos rivales (H42)
    var match = create(jornada1, roque, anaga, PLAYED);

    // Cuando: la coordinación guarda 3-1 sin sets
    result(authTokens.admin(), match, "{\"homeSets\":3,\"awaySets\":1}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("FINISHED"))
        .andExpect(jsonPath("$.homeSets").value(3))
        .andExpect(jsonPath("$.sets", hasSize(0)));

    // Entonces: suma en la clasificación, pero no en el cociente de puntos
    mockMvc
        .perform(get("/api/v1/competitions/" + liga + "/standings"))
        .andExpect(jsonPath("$[0].team.name").value("Roque Vóley"))
        .andExpect(jsonPath("$[0].points").value(3))
        .andExpect(jsonPath("$[0].setsWon").value(3))
        .andExpect(jsonPath("$[0].gamePointsWon").value(0))
        .andExpect(jsonPath("$[0].gamePointsLost").value(0));
    var row =
        jdbc.queryForMap("SELECT action, CAST(new_value AS CHAR) AS new_value FROM audit_log");
    assertThat(row).containsEntry("action", "RESULT_ENTERED");
    assertThat((List<Integer>) JsonPath.read((String) row.get("new_value"), "$.sets")).isEmpty();
  }

  @Test
  void shouldAcceptOptionalSetsBetweenRivalsAndRejectAnImpossibleScore() throws Exception {
    var withSets = create(jornada1, roque, anaga, PLAYED);
    result(authTokens.admin(), withSets, THREE_ONE)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sets", hasSize(4)));

    var impossible = create(jornada2, anaga, roque, PLAYED);
    result(authTokens.admin(), impossible, "{\"homeSets\":3,\"awaySets\":3}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("homeSets"));
    result(authTokens.admin(), impossible, "{\"homeSets\":3}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("awaySets"));
    // Los sets, si llegan, se validan igual
    result(authTokens.admin(), impossible, sets("25-20", "25-24", "25-20"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sets[1]"));
    // El entrenador no entrena a ninguno de los dos
    result(coach, impossible, "{\"homeSets\":3,\"awaySets\":0}").andExpect(status().isForbidden());
  }

  @Test
  void shouldRequireTheSetsWhenAClubTeamPlays() throws Exception {
    var match = create(jornada1, chicharros, roque, PLAYED);

    result(authTokens.admin(), match, "{\"homeSets\":3,\"awaySets\":1}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sets"))
        .andExpect(jsonPath("$.errors[0].message").value("Faltan los puntos de cada set"));
    countRows(0, 0);
  }

  private void countRows(int sets, int auditRows) {
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM match_sets", Integer.class))
        .isEqualTo(sets);
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_log", Integer.class))
        .isEqualTo(auditRows);
  }

  private ResultActions result(String token, long match, String body) throws Exception {
    var request =
        put(MATCHES + "/" + match + "/result")
            .contentType(MediaType.APPLICATION_JSON)
            .content(body);
    if (token != null) {
      request.header(HttpHeaders.AUTHORIZATION, token);
    }
    return mockMvc.perform(request);
  }

  /** Cuerpo de {@code PUT …/result} con los sets en orden, «local-visitante». */
  static String sets(String... points) {
    var json = new StringBuilder("{\"sets\":[");
    for (int i = 0; i < points.length; i++) {
      var parts = points[i].split("-");
      json.append(i == 0 ? "" : ",")
          .append(
              "{\"number\":%d,\"homePoints\":%s,\"awayPoints\":%s}"
                  .formatted(i + 1, parts[0], parts[1]));
    }
    return json.append("]}").toString();
  }

  private long matchday(int number) throws Exception {
    return id(
        mockMvc.perform(
            admin(post("/api/v1/matchdays"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"competitionId\":" + liga + ",\"number\":" + number + "}")));
  }

  private long team(String name, boolean ownClub) throws Exception {
    return id(
        mockMvc.perform(
            admin(post("/api/v1/teams"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"seasonId\":%d,\"categoryId\":%d,\"name\":\"%s\",\"ownClub\":%s}"
                        .formatted(season, cadeteFemenina, name, ownClub))));
  }

  private long create(long matchdayId, long home, long away, String startsAt) throws Exception {
    return id(
        mockMvc.perform(
            admin(post(MATCHES))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"matchdayId\":%d,\"homeTeamId\":%d,\"awayTeamId\":%d,\"startsAt\":\"%s\"}"
                        .formatted(matchdayId, home, away, startsAt))));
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
