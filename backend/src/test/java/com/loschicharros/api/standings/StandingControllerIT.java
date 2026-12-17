package com.loschicharros.api.standings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Clasificación calculada con los resultados (issue #282, H39; RNF-45 y RNF-46). */
class StandingControllerIT extends AbstractIntegrationTest {

  private static final String MATCHES = "/api/v1/matches";

  @Autowired private JdbcTemplate jdbc;
  @Autowired private StandingsAtStartup atStartup;

  private long season;
  private long cadeteFemenina;
  private long liga;
  private String standings;
  private long chicharros;
  private long roque;
  private long anaga;

  @BeforeEach
  void createCompetitionAndTeams() throws Exception {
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
                        "{\"seasonId\":"
                            + season
                            + ",\"categoryId\":"
                            + cadeteFemenina
                            + ",\"name\":\"Liga Insular\"}")));
    standings = "/api/v1/competitions/" + liga + "/standings";
    chicharros = team("Los Chicharros V.C.");
    roque = team("Roque Vóley");
    anaga = team("Anaga Vóley");
  }

  @Test
  void shouldRecalculateStandingsEveryTimeAMatchChanges() throws Exception {
    // Dado: una competición sin partidos tiene la tabla vacía
    mockMvc.perform(get(standings)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    var jornada1 = matchday(1);
    var jornada2 = matchday(2);
    var primero = match(jornada1, chicharros, roque, "2026-10-03T09:30:00Z");
    var segundo = match(jornada2, anaga, chicharros, "2026-10-10T09:30:00Z");

    // Entonces: los equipos con partido ya están, a cero y sin empate que resolver
    mockMvc
        .perform(get(standings))
        .andExpect(
            jsonPath(
                "$[*].team.name", contains("Anaga Vóley", "Los Chicharros V.C.", "Roque Vóley")))
        .andExpect(jsonPath("$[*].points", contains(0, 0, 0)))
        .andExpect(jsonPath("$[*].tieUnresolved", contains(false, false, false)))
        .andExpect(jsonPath("$[0].form", hasSize(0)));

    // Cuando: Chicharros gana 3-1 a Roque y 2-3 en casa de Anaga
    score(primero, 3, 1);
    score(segundo, 2, 3);

    // Entonces: la tabla pública se ha recalculado sola, sin sesión
    mockMvc
        .perform(get(standings))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$[*].team.name", contains("Los Chicharros V.C.", "Anaga Vóley", "Roque Vóley")))
        .andExpect(jsonPath("$[*].position", contains(1, 2, 3)))
        .andExpect(jsonPath("$[*].points", contains(5, 1, 0)))
        .andExpect(jsonPath("$[0].played").value(2))
        .andExpect(jsonPath("$[0].won").value(2))
        .andExpect(jsonPath("$[0].setsWon").value(6))
        .andExpect(jsonPath("$[0].setsLost").value(3))
        .andExpect(jsonPath("$[0].gamePointsWon").value(200))
        .andExpect(jsonPath("$[0].gamePointsLost").value(185))
        .andExpect(jsonPath("$[0].penaltyPoints").value(0))
        .andExpect(jsonPath("$[0].form", contains("W", "W")))
        .andExpect(jsonPath("$[1].form", contains("L")));

    // Al aplazar un partido jugado pierde el resultado y deja de sumar
    mockMvc
        .perform(
            admin(patch(MATCHES + "/" + segundo))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"POSTPONED\"}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(get(standings))
        .andExpect(
            jsonPath(
                "$[*].team.name", contains("Los Chicharros V.C.", "Roque Vóley", "Anaga Vóley")))
        .andExpect(jsonPath("$[*].points", contains(3, 0, 0)));

    // Al borrar un partido, su equipo deja la tabla si ya no juega ninguno
    mockMvc.perform(admin(delete(MATCHES + "/" + primero))).andExpect(status().isNoContent());
    mockMvc
        .perform(get(standings))
        .andExpect(jsonPath("$[*].team.name", contains("Anaga Vóley", "Los Chicharros V.C.")))
        .andExpect(jsonPath("$[*].position", contains(1, 2)));
  }

  @Test
  void shouldShareThePositionWhenTiedInEverythingAndGiveTheSameTableWhenRecalculated()
      throws Exception {
    // Dado: un círculo, cada uno gana 3-1 a otro, y un cuarto equipo que aún no ha jugado
    var tabaiba = team("Club Voleibol Tabaiba");
    score(match(matchday(1), chicharros, roque, "2026-10-03T09:30:00Z"), 3, 1);
    score(match(matchday(2), roque, anaga, "2026-10-10T09:30:00Z"), 3, 1);
    var jornada3 = matchday(3);
    score(match(jornada3, anaga, chicharros, "2026-10-17T09:30:00Z"), 3, 1);
    match(jornada3, tabaiba, roque, "2027-03-20T09:30:00Z");

    // Entonces: los tres comparten el 1.º, por nombre, y el siguiente es el 4.º
    var before =
        mockMvc
            .perform(get(standings))
            .andExpect(
                jsonPath(
                    "$[*].team.name",
                    contains(
                        "Anaga Vóley",
                        "Los Chicharros V.C.",
                        "Roque Vóley",
                        "Club Voleibol Tabaiba")))
            .andExpect(jsonPath("$[*].position", contains(1, 1, 1, 4)))
            .andExpect(jsonPath("$[*].tieUnresolved", contains(true, true, true, false)))
            .andReturn()
            .getResponse()
            .getContentAsString();

    // Cuando: se recalcula todo desde cero, como al arrancar la API
    atStartup.recalculateAll();

    // Entonces: la misma tabla (RNF-46)
    var after = mockMvc.perform(get(standings)).andReturn().getResponse().getContentAsString();
    assertThat(after).isEqualTo(before);
  }

  @Test
  void shouldShowTheFormOfTheCompetitionInStandingsAndOfAllCompetitionsInTheTeam()
      throws Exception {
    // Dado: en la liga, Chicharros gana a Roque y pierde con Anaga; después gana en la copa
    score(match(matchday(1), chicharros, roque, "2026-10-03T09:30:00Z"), 3, 1);
    score(match(matchday(2), anaga, chicharros, "2026-10-10T09:30:00Z"), 3, 0);
    var copa =
        id(
            mockMvc.perform(
                admin(post("/api/v1/competitions"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"seasonId\":"
                            + season
                            + ",\"categoryId\":"
                            + cadeteFemenina
                            + ",\"name\":\"Copa Insular\"}")));
    var jornadaCopa =
        id(
            mockMvc.perform(
                admin(post("/api/v1/matchdays"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"competitionId\":" + copa + ",\"number\":1}")));
    score(match(jornadaCopa, chicharros, anaga, "2026-10-17T09:30:00Z"), 3, 2);
    var tabaiba = team("Club Voleibol Tabaiba");

    // Entonces: en la liga, solo sus partidos de la liga, el más reciente primero
    mockMvc
        .perform(get(standings))
        .andExpect(
            jsonPath("$[?(@.team.name == 'Los Chicharros V.C.')].form[*]", contains("L", "W")))
        .andExpect(jsonPath("$[?(@.team.name == 'Anaga Vóley')].form[*]", contains("W")));
    // En la página del equipo, todos sus partidos de la temporada, sin sesión
    mockMvc
        .perform(get("/api/v1/teams/" + chicharros))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.form", contains("W", "L", "W")));
    mockMvc.perform(get("/api/v1/teams/" + tabaiba)).andExpect(jsonPath("$.form", hasSize(0)));
  }

  @Test
  void shouldNotLetAnyoneEditTheStandingsByHand() throws Exception {
    mockMvc
        .perform(admin(put(standings)).contentType(MediaType.APPLICATION_JSON).content("[]"))
        .andExpect(status().isMethodNotAllowed());
    mockMvc.perform(get("/api/v1/competitions/999999/standings")).andExpect(status().isNotFound());
  }

  private long team(String name) throws Exception {
    return id(
        mockMvc.perform(
            admin(post("/api/v1/teams"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"seasonId\":"
                        + season
                        + ",\"categoryId\":"
                        + cadeteFemenina
                        + ",\"name\":\""
                        + name
                        + "\",\"ownClub\":false}")));
  }

  private long matchday(int number) throws Exception {
    return id(
        mockMvc.perform(
            admin(post("/api/v1/matchdays"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"competitionId\":" + liga + ",\"number\":" + number + "}")));
  }

  private long match(long matchdayId, long home, long away, String startsAt) throws Exception {
    return id(
        mockMvc.perform(
            admin(post(MATCHES))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"matchdayId\":%d,\"homeTeamId\":%d,\"awayTeamId\":%d,\"startsAt\":\"%s\"}"
                        .formatted(matchdayId, home, away, startsAt))));
  }

  /** Registra el resultado con sets de 25-20 (15-10 el quinto); el perdedor gana los primeros. */
  private void score(long match, int homeSets, int awaySets) throws Exception {
    mockMvc
        .perform(
            admin(put(MATCHES + "/" + match + "/result"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(sets(homeSets, awaySets)))
        .andExpect(status().isOk());
  }

  static String sets(int homeSets, int awaySets) {
    var homeWins = homeSets > awaySets;
    var loserSets = Math.min(homeSets, awaySets);
    var json = new StringBuilder("{\"sets\":[");
    for (int n = 1; n <= homeSets + awaySets; n++) {
      var winnerTakes = n > loserSets;
      var homeTakes = winnerTakes == homeWins;
      var win = n == 5 ? 15 : 25;
      var lose = n == 5 ? 10 : 20;
      json.append(n == 1 ? "" : ",")
          .append(
              "{\"number\":%d,\"homePoints\":%d,\"awayPoints\":%d}"
                  .formatted(n, homeTakes ? win : lose, homeTakes ? lose : win));
    }
    return json.append("]}").toString();
  }

  private static long id(ResultActions result) throws Exception {
    var body =
        result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  /** Las escrituras son del administrador: cada una lleva su token. */
  private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, authTokens.admin());
  }
}
