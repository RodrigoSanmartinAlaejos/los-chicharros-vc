package com.loschicharros.api.callups;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

/** Responder a una convocatoria (issue #288, H45): mis convocatorias, tutor, plazo y permisos. */
class CallUpAnswerIT extends AbstractIntegrationTest {

  private static final String MATCHES = "/api/v1/matches";

  @Autowired private JdbcTemplate jdbc;

  private long season;
  private long liga;
  private long cadete;
  private long roque;
  private long match;
  private long later;
  private long played;
  private long lucia;
  private long nerea;
  private String luciaToken;
  private String motherToken;
  private String strangerToken;
  private long motherAccount;

  @BeforeEach
  void createCallUps() throws Exception {
    season =
        id(
            mockMvc.perform(
                admin(post("/api/v1/seasons"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"name\":\"2026-27\",\"startDate\":\"2026-09-01\","
                            + "\"endDate\":\"2027-06-30\",\"active\":true}")));
    var cadeteFemenina =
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
    cadete = team("Los Chicharros Cadete F.", cadeteFemenina, true);
    roque = team("Roque Vóley", cadeteFemenina, false);

    // Lucía, adulta con cuenta; Nerea, menor, con su madre Rosa como tutora con cuenta
    lucia = person("Lucía", "Martín Díaz", LocalDate.of(2000, 1, 1));
    nerea = person("Nerea", "Afonso Ruiz", LocalDate.of(2011, 2, 2));
    var rosa = person("Rosa", "Ruiz Pérez", LocalDate.of(1980, 3, 3));
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'MOTHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        rosa,
        nerea);
    luciaToken = account(lucia, "lucia@correo.example", Role.MEMBER);
    motherAccount = accountId(rosa, "rosa@correo.example", Role.GUARDIAN);
    motherToken = authTokens.bearer(motherAccount, List.of("MEMBER", "GUARDIAN"));
    strangerToken =
        account(
            person("Ana", "Otra Vez", LocalDate.of(1990, 1, 1)), "ana@correo.example", Role.MEMBER);

    // Dos próximos partidos (uno con el plazo abierto y otro más tarde) y uno ya jugado
    match = create(1, "2027-05-15T10:00:00Z");
    later = create(2, "2027-05-22T10:00:00Z");
    played = create(3, "2026-10-03T09:30:00Z");
    for (var person : List.of(lucia, nerea)) {
      callUp(match, person, "2027-05-13 19:00:00");
      callUp(later, person, "2027-05-20 19:00:00");
      callUp(played, person, "2026-10-01 19:00:00");
    }
  }

  @Test
  void shouldAnswerNotAttendingWithACommentThatTheCoachSees() throws Exception {
    // Dado: estoy convocada; cuando: respondo «no asisto» con «tengo examen»
    answer(luciaToken, callUpOf(match, lucia), "NOT_ATTENDING", "  tengo examen ")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.response").value("NOT_ATTENDING"))
        .andExpect(jsonPath("$.comment").value("tengo examen"))
        .andExpect(jsonPath("$.mine").value(true))
        .andExpect(jsonPath("$.open").value(true))
        .andExpect(jsonPath("$.respondedAt").isNotEmpty())
        .andExpect(jsonPath("$.match.id").value(match))
        .andExpect(jsonPath("$.team.id").value(cadete));

    // Entonces: el entrenador (o la coordinación) ve la respuesta y el comentario
    mockMvc
        .perform(admin(get(MATCHES + "/" + match + "/call-ups")))
        .andExpect(jsonPath("$.notAttending").value(1))
        .andExpect(jsonPath("$.pending").value(1))
        .andExpect(
            jsonPath("$.entries[?(@.person.id == %d)].comment".formatted(lucia))
                .value(contains("tengo examen")));
  }

  @Test
  void shouldLetTheGuardianAnswerForTheMinor() throws Exception {
    answer(motherToken, callUpOf(match, nerea), "ATTENDING", null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.mine").value(false))
        .andExpect(jsonPath("$.person.id").value(nerea))
        .andExpect(jsonPath("$.response").value("ATTENDING"));

    // La respuesta queda en la convocatoria de Nerea, con la cuenta de su madre
    var row =
        jdbc.queryForMap(
            "SELECT response, responded_by FROM call_ups WHERE match_id = ? AND person_id = ?",
            match,
            nerea);
    assertThat(row).containsEntry("response", "ATTENDING");
    assertThat(((Number) row.get("responded_by")).longValue()).isEqualTo(motherAccount);
  }

  @Test
  void shouldChangeTheAnswerBeforeTheDeadline() throws Exception {
    var id = callUpOf(match, lucia);
    answer(luciaToken, id, "NOT_ATTENDING", "tengo examen").andExpect(status().isOk());

    answer(luciaToken, id, "ATTENDING", null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.response").value("ATTENDING"))
        .andExpect(jsonPath("$.comment").isEmpty());
  }

  @Test
  void shouldNotChangeAnythingOnceTheDeadlineHasPassed() throws Exception {
    var id = callUpOf(played, lucia);

    answer(luciaToken, id, "ATTENDING", null)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value(containsString("El plazo para responder terminó")))
        .andExpect(jsonPath("$.detail").value(containsString("a las 20:00")));
    assertThat(jdbc.queryForObject("SELECT response FROM call_ups WHERE id = ?", String.class, id))
        .isEqualTo("PENDING");
  }

  @Test
  void shouldHideCallUpsOfOtherPeople() throws Exception {
    // Lo ajeno da 404: ni otra persona ni la tutora con una convocatoria de alguien que no es suyo
    answer(strangerToken, callUpOf(match, lucia), "ATTENDING", null)
        .andExpect(status().isNotFound());
    answer(motherToken, callUpOf(match, lucia), "ATTENDING", null).andExpect(status().isNotFound());
    answer(luciaToken, 999999, "ATTENDING", null).andExpect(status().isNotFound());
    // Pendiente no es una respuesta; un comentario de 201 caracteres, tampoco
    answer(luciaToken, callUpOf(match, lucia), "PENDING", null).andExpect(status().isBadRequest());
    answer(luciaToken, callUpOf(match, lucia), "ATTENDING", "x".repeat(201))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("comment"));
    mockMvc
        .perform(
            put("/api/v1/call-ups/" + callUpOf(match, lucia))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"response\":\"ATTENDING\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldListMyCallUpsAndThoseOfMyMinors() throws Exception {
    answer(luciaToken, callUpOf(later, lucia), "ATTENDING", null).andExpect(status().isOk());

    // Por defecto, las de los partidos que no se han jugado, de la más próxima a la más lejana
    mine(luciaToken, null)
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[*].match.id", contains((int) match, (int) later)))
        .andExpect(jsonPath("$[0].respondBy").value("2027-05-13T19:00:00Z"));
    // Pendientes: sin responder y con plazo
    mine(luciaToken, "pending").andExpect(jsonPath("$[*].match.id", contains((int) match)));
    // Todas: también la del partido ya jugado
    mine(luciaToken, "all")
        .andExpect(jsonPath("$", hasSize(3)))
        .andExpect(jsonPath("$[0].match.id").value(played))
        .andExpect(jsonPath("$[0].open").value(false));
    // La tutora ve las de su menor
    mine(motherToken, null)
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].person.id").value(nerea))
        .andExpect(jsonPath("$[0].mine").value(false));
    mine(strangerToken, null).andExpect(jsonPath("$", hasSize(0)));
    mine(luciaToken, "otra").andExpect(status().isBadRequest());
  }

  private ResultActions answer(String token, long id, String response, String comment)
      throws Exception {
    var body =
        comment == null
            ? "{\"response\":\"%s\"}".formatted(response)
            : "{\"response\":\"%s\",\"comment\":\"%s\"}".formatted(response, comment);
    return mockMvc.perform(
        put("/api/v1/call-ups/" + id)
            .header(HttpHeaders.AUTHORIZATION, token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private ResultActions mine(String token, String status) throws Exception {
    var request = get("/api/v1/me/call-ups").header(HttpHeaders.AUTHORIZATION, token);
    if (status != null) {
      request.param("status", status);
    }
    return mockMvc.perform(request);
  }

  private long callUpOf(long matchId, long personId) {
    return jdbc.queryForObject(
        "SELECT id FROM call_ups WHERE match_id = ? AND person_id = ?",
        Long.class,
        matchId,
        personId);
  }

  private void callUp(long matchId, long personId, String respondBy) {
    jdbc.update(
        "INSERT INTO call_ups (match_id, team_id, person_id, respond_by, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        matchId,
        cadete,
        personId,
        respondBy);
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

  private long accountId(long person, String email, Role role) {
    var account = authTokens.createUser(email, null, true, role);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", person, account);
    return account;
  }

  private String account(long person, String email, Role role) {
    return authTokens.bearer(accountId(person, email, role), List.of(role.name()));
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

  private long create(int number, String startsAt) throws Exception {
    var matchday =
        id(
            mockMvc.perform(
                admin(post("/api/v1/matchdays"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"competitionId\":%d,\"number\":%d}".formatted(liga, number))));
    return id(
        mockMvc.perform(
            admin(post(MATCHES))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"matchdayId\":%d,\"homeTeamId\":%d,\"awayTeamId\":%d,\"startsAt\":\"%s\"}"
                        .formatted(matchday, cadete, roque, startsAt))));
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
