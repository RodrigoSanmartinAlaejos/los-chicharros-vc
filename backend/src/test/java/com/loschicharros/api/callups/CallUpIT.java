package com.loschicharros.api.callups;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Convocar a un partido (issue #287, H44): candidatos, convocatoria, permisos y RNF-50. */
class CallUpIT extends AbstractIntegrationTest {

  private static final String MATCHES = "/api/v1/matches";
  private static final String KICK_OFF = "2027-05-15T10:00:00Z";
  private static final String THURSDAY = "2027-05-13T19:00:00Z";

  @Autowired private JdbcTemplate jdbc;

  private long season;
  private long liga;
  private long jornada;
  private long cadete;
  private long infantil;
  private long juvenil;
  private long roque;
  private long match;
  private final List<Long> roster = new ArrayList<>();
  private long paulaHernandez;
  private long paulaRivero;
  private String coach;
  private String otherCoach;

  @BeforeEach
  void createTeamsPlayersAndMatch() throws Exception {
    season =
        id(
            mockMvc.perform(
                admin(post("/api/v1/seasons"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"name\":\"2026-27\",\"startDate\":\"2026-09-01\","
                            + "\"endDate\":\"2027-06-30\",\"active\":true}")));
    var cadeteFemenina = category("Cadete");
    liga =
        id(
            mockMvc.perform(
                admin(post("/api/v1/competitions"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"seasonId\":%d,\"categoryId\":%d,\"name\":\"Liga Insular\"}"
                            .formatted(season, cadeteFemenina))));
    jornada =
        id(
            mockMvc.perform(
                admin(post("/api/v1/matchdays"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"competitionId\":" + liga + ",\"number\":9}")));
    cadete = team("Los Chicharros Cadete F.", cadeteFemenina, true);
    roque = team("Roque Vóley", cadeteFemenina, false);
    infantil = team("Los Chicharros Infantil F.", category("Infantil"), true);
    juvenil = team("Los Chicharros Juvenil F.", category("Juvenil"), true);

    // 11 jugadoras de la plantilla, del dorsal 1 al 11 (adultas: sin tutores)
    String[] names = {
      "Lucía Martín", "Nerea Afonso", "Irene Pérez", "Ainhoa Pérez", "Daniela García",
      "Carla Rodríguez", "Sara Méndez", "Alba Torres", "Marta Cabrera", "Noa Hernández",
      "Elena Díaz"
    };
    for (var i = 0; i < names.length; i++) {
      var parts = names[i].split(" ");
      var person = person(parts[0], parts[1], LocalDate.of(2000, 1, 1), "600 00" + i);
      member(cadete, person, "PLAYER", i + 1);
      roster.add(person);
    }
    // Paula Hernández, menor del infantil, con su madre; Paula Rivero, del juvenil
    paulaHernandez = person("Paula", "Hernández Ruiz", LocalDate.of(2013, 3, 3), "611 111 111");
    member(infantil, paulaHernandez, "PLAYER", 4);
    var mother = person("Rosa", "Ruiz Díaz", LocalDate.of(1980, 5, 5), "622 222 222");
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'MOTHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        mother,
        paulaHernandez);
    paulaRivero = person("Paula", "Rivero Sosa", LocalDate.of(2009, 6, 6), "633 333 333");
    member(juvenil, paulaRivero, "PLAYER", 8);

    // Jorge entrena el cadete; Ana, el infantil
    coach = coachOf(cadete, "Jorge", "jorge@correo.example");
    otherCoach = coachOf(infantil, "Ana", "ana@correo.example");

    match = create(cadete, roque, KICK_OFF);
  }

  @Test
  void shouldCallUpTenPlayersOfTheRosterWithADeadline() throws Exception {
    // Dado: el partido es el sábado; cuando: Jorge convoca a 10 con fecha límite el jueves
    callUp(coach, match, cadete, THURSDAY, roster.subList(0, 10))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.matchId").value(match))
        .andExpect(jsonPath("$.team.id").value(cadete))
        .andExpect(jsonPath("$.respondBy").value("2027-05-13T19:00:00Z"))
        .andExpect(jsonPath("$.pending").value(10))
        .andExpect(jsonPath("$.attending").value(0))
        .andExpect(jsonPath("$.entries", hasSize(10)))
        .andExpect(jsonPath("$.entries[0].shirtNumber").value(1))
        .andExpect(jsonPath("$.entries[0].person.phone").value("600 000"))
        .andExpect(jsonPath("$.entries[*].response", everyItem(is("PENDING"))))
        .andExpect(jsonPath("$.entries[*].fromOtherTeam", everyItem(is(false))));

    // Entonces: cada una tiene su convocatoria pendiente, con la misma fecha límite
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM call_ups WHERE match_id = ? AND response = 'PENDING'"
                    + " AND respond_by = '2027-05-13 19:00:00'",
                Integer.class,
                match))
        .isEqualTo(10);
    // Y el GET devuelve lo mismo para volver a abrirla
    mockMvc
        .perform(get(MATCHES + "/" + match + "/call-ups").header(HttpHeaders.AUTHORIZATION, coach))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.entries", hasSize(10)))
        .andExpect(jsonPath("$.pending").value(10));
  }

  @Test
  void shouldAddAPlayerOfAnotherTeamOfTheClubFoundByName() throws Exception {
    // Dado: falta una jugadora; cuando: busca «paula» (y «hernandez», sin tilde)
    candidates(coach, match, cadete, "paula")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].person.id", contains((int) paulaHernandez, (int) paulaRivero)))
        .andExpect(jsonPath("$[0].team.id").value(infantil))
        .andExpect(jsonPath("$[0].shirtNumber").value(4))
        .andExpect(jsonPath("$[0].inRoster").value(false));
    candidates(coach, match, cadete, "HERNANDEZ")
        .andExpect(jsonPath("$[*].person.id", contains((int) paulaHernandez)));

    // y la añade a las de la plantilla
    var people = new ArrayList<>(roster.subList(0, 10));
    people.add(paulaHernandez);
    callUp(coach, match, cadete, THURSDAY, people)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.pending").value(11));

    // Entonces: queda convocada como las demás, marcada con su equipo y con el teléfono de su madre
    mockMvc
        .perform(get(MATCHES + "/" + match + "/call-ups").header(HttpHeaders.AUTHORIZATION, coach))
        .andExpect(jsonPath("$.entries[10].person.id").value(paulaHernandez))
        .andExpect(jsonPath("$.entries[10].fromOtherTeam").value(true))
        .andExpect(jsonPath("$.entries[10].originTeam.id").value(infantil))
        .andExpect(jsonPath("$.entries[10].response").value("PENDING"))
        .andExpect(jsonPath("$.entries[10].person.phone").value("611 111 111"))
        .andExpect(jsonPath("$.entries[10].guardians[0].fullName").value("Rosa Ruiz Díaz"))
        .andExpect(jsonPath("$.entries[10].guardians[0].phone").value("622 222 222"));
  }

  @Test
  void shouldListTheRosterAndLimitTheSearchToTwenty() throws Exception {
    candidates(coach, match, cadete, null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(11)))
        .andExpect(jsonPath("$[0].shirtNumber").value(1))
        .andExpect(jsonPath("$[*].inRoster", everyItem(is(true))));

    for (var i = 0; i < 25; i++) {
      member(juvenil, person("Ana", "Prueba " + i, LocalDate.of(2009, 1, 1), null), "PLAYER", null);
    }
    candidates(coach, match, cadete, "prueba").andExpect(jsonPath("$", hasSize(20)));
    // Equipo que no es del club o que no juega el partido: 400
    candidates(authTokens.admin(), match, roque, null)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("teamId"));
    candidates(authTokens.admin(), match, juvenil, null).andExpect(status().isBadRequest());
  }

  @Test
  void shouldRejectADeadlineAfterTheMatchOrAlreadyPast() throws Exception {
    for (var deadline : List.of("2027-05-15T10:30:00Z", "2026-01-01T10:00:00Z")) {
      callUp(coach, match, cadete, deadline, roster.subList(0, 10))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.errors[0].field").value("respondBy"));
    }
    countCallUps(0);
  }

  @Test
  void shouldNotLetTheCoachOfAnotherTeamCallUp() throws Exception {
    callUp(otherCoach, match, cadete, THURSDAY, roster.subList(0, 10))
        .andExpect(status().isForbidden());
    candidates(otherCoach, match, cadete, null).andExpect(status().isForbidden());
    mockMvc
        .perform(
            get(MATCHES + "/" + match + "/call-ups").header(HttpHeaders.AUTHORIZATION, otherCoach))
        .andExpect(status().isForbidden());
    countCallUps(0);
  }

  @Test
  void shouldKeepTheAnswersOfThoseWhoStayAndDropTheRest() throws Exception {
    callUp(coach, match, cadete, THURSDAY, roster.subList(0, 10)).andExpect(status().isOk());
    jdbc.update(
        "UPDATE call_ups SET response = 'ATTENDING', comment = 'Llego justa'"
            + " WHERE person_id = ?",
        roster.get(0));
    jdbc.update(
        "UPDATE call_ups SET response = 'NOT_ATTENDING' WHERE person_id = ?", roster.get(9));

    // Quita a la décima y añade a la undécima, con otra fecha límite
    var people = new ArrayList<>(roster.subList(0, 9));
    people.add(roster.get(10));
    callUp(coach, match, cadete, "2027-05-14T19:00:00Z", people)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.attending").value(1))
        .andExpect(jsonPath("$.notAttending").value(0))
        .andExpect(jsonPath("$.pending").value(9))
        .andExpect(jsonPath("$.respondBy").value("2027-05-14T19:00:00Z"))
        .andExpect(jsonPath("$.entries[0].comment").value("Llego justa"));
    assertThat(
            jdbc.queryForList(
                "SELECT person_id FROM call_ups WHERE match_id = ?", Long.class, match))
        .doesNotContain(roster.get(9))
        .contains(roster.get(10));
  }

  @Test
  void shouldOnlyCallUpPlayersOfTheClubForMatchesThatHaveNotStarted() throws Exception {
    // Una jugadora del rival (o cualquiera que no juega en el club): 400 en su posición
    var rival = person("Laura", "Rival", LocalDate.of(2009, 1, 1), null);
    member(roque, rival, "PLAYER", 5);
    callUp(coach, match, cadete, THURSDAY, List.of(roster.get(0), rival))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("personIds[1]"));
    // Sin nadie, 400; el rival no convoca, 400
    callUp(coach, match, cadete, THURSDAY, List.of()).andExpect(status().isBadRequest());
    callUp(authTokens.admin(), match, roque, THURSDAY, List.of(rival))
        .andExpect(status().isBadRequest());

    // Un partido ya empezado o aplazado: 409
    var played = create(cadete, roque, "2026-10-03T09:30:00Z");
    callUp(coach, played, cadete, THURSDAY, roster.subList(0, 10)).andExpect(status().isConflict());
    mockMvc
        .perform(
            admin(patch(MATCHES + "/" + match))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"POSTPONED\"}"))
        .andExpect(status().isOk());
    callUp(coach, match, cadete, THURSDAY, roster.subList(0, 10)).andExpect(status().isConflict());
    callUp(coach, 999999, cadete, THURSDAY, roster).andExpect(status().isNotFound());
    countCallUps(0);
  }

  @Test
  void shouldHideThePhoneOfPlayersOfOtherTeamsOnceTheMatchHasStarted() throws Exception {
    // Dado: un partido que ya empezó, con una de la plantilla y una del infantil convocadas
    var played = create(cadete, roque, "2026-10-03T09:30:00Z");
    for (var person : List.of(roster.get(0), paulaHernandez)) {
      jdbc.update(
          "INSERT INTO call_ups (match_id, team_id, person_id, respond_by, created_at, updated_at)"
              + " VALUES (?, ?, ?, '2026-10-01 19:00:00', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
          played,
          cadete,
          person);
    }

    // Entonces: el teléfono de la de otro equipo (y el de su madre) ya no llega; el de la
    // plantilla, sí (RNF-50)
    mockMvc
        .perform(get(MATCHES + "/" + played + "/call-ups").header(HttpHeaders.AUTHORIZATION, coach))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.entries[0].person.phone").value("600 000"))
        .andExpect(jsonPath("$.entries[1].fromOtherTeam").value(true))
        .andExpect(jsonPath("$.entries[1].person.phone").isEmpty())
        .andExpect(jsonPath("$.entries[1].guardians[0].fullName").value("Rosa Ruiz Díaz"))
        .andExpect(jsonPath("$.entries[1].guardians[0].phone").isEmpty());
  }

  @Test
  void shouldMoveTheDeadlineWhenTheMatchIsBroughtForward() throws Exception {
    callUp(coach, match, cadete, THURSDAY, roster.subList(0, 10)).andExpect(status().isOk());

    // El partido pasa al miércoles, antes de la fecha límite del jueves
    mockMvc
        .perform(
            admin(patch(MATCHES + "/" + match))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"startsAt\":\"2027-05-12T17:00:00Z\"}"))
        .andExpect(status().isOk());

    // Se compara como texto: la columna guarda UTC
    assertThat(
            jdbc.queryForList(
                "SELECT DISTINCT DATE_FORMAT(respond_by, '%Y-%m-%d %H:%i') FROM call_ups"
                    + " WHERE match_id = ?",
                String.class, match))
        .containsExactly("2027-05-12 17:00");
  }

  @Test
  void shouldShowAnEmptySheetWithoutCallUp() throws Exception {
    mockMvc
        .perform(get(MATCHES + "/" + match + "/call-ups").header(HttpHeaders.AUTHORIZATION, coach))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.team").isEmpty())
        .andExpect(jsonPath("$.respondBy").isEmpty())
        .andExpect(jsonPath("$.pending").value(0))
        .andExpect(jsonPath("$.entries", hasSize(0)));
  }

  private void countCallUps(int expected) {
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM call_ups", Integer.class))
        .isEqualTo(expected);
  }

  private ResultActions callUp(
      String token, long matchId, long teamId, String respondBy, List<Long> people)
      throws Exception {
    var ids = people.stream().map(String::valueOf).collect(Collectors.joining(","));
    return mockMvc.perform(
        put(MATCHES + "/" + matchId + "/call-ups")
            .header(HttpHeaders.AUTHORIZATION, token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                "{\"teamId\":%d,\"respondBy\":\"%s\",\"personIds\":[%s]}"
                    .formatted(teamId, respondBy, ids)));
  }

  private ResultActions candidates(String token, long matchId, long teamId, String search)
      throws Exception {
    var request =
        get(MATCHES + "/" + matchId + "/call-ups/candidates")
            .header(HttpHeaders.AUTHORIZATION, token)
            .param("teamId", String.valueOf(teamId));
    if (search != null) {
      request.param("search", search);
    }
    return mockMvc.perform(request);
  }

  private long category(String name) {
    return jdbc.queryForObject(
        "SELECT id FROM categories WHERE name = ? AND gender = 'FEMALE'", Long.class, name);
  }

  private long person(String firstName, String lastName, LocalDate birthDate, String phone) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, phone, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, ?, ?, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName,
        birthDate,
        phone);
    return jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
  }

  private void member(long team, long person, String type, Integer shirtNumber) {
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, shirt_number, created_at,"
            + " updated_at) VALUES (?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        team,
        person,
        type,
        shirtNumber);
  }

  private String coachOf(long team, String firstName, String email) {
    var person = person(firstName, "Entrenador", LocalDate.of(1984, 4, 2), null);
    member(team, person, "COACH", null);
    var account = authTokens.createUser(email, null, true, Role.COACH);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", person, account);
    return authTokens.bearer(account, List.of("COACH"));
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

  private long create(long home, long away, String startsAt) throws Exception {
    var matchday =
        id(
            mockMvc.perform(
                admin(post("/api/v1/matchdays"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"competitionId\":%d,\"number\":%d}"
                            .formatted(
                                liga,
                                10
                                    + jdbc.queryForObject(
                                        "SELECT COUNT(*) FROM matchdays", Integer.class)))));
    return id(
        mockMvc.perform(
            admin(post(MATCHES))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"matchdayId\":%d,\"homeTeamId\":%d,\"awayTeamId\":%d,\"startsAt\":\"%s\"}"
                        .formatted(matchday, home, away, startsAt))));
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
