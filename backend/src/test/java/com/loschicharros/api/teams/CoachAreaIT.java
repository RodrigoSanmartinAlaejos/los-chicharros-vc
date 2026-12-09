package com.loschicharros.api.teams;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/**
 * Área de entrenador (H33, #197): plantilla privada, dorsal y posición, foto y escudo, con un
 * equipo propio y uno ajeno. {@code ContractRolesIT} deja fuera al entrenador («solo lo suyo»).
 */
class CoachAreaIT extends AbstractIntegrationTest {

  private static final LocalDate ADULT = LocalDate.of(1985, 3, 14);
  private static final LocalDate CHILD = LocalDate.now().minusYears(15);
  private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0};

  @Autowired private JdbcTemplate jdbc;

  private String coach;
  private long cadete;
  private long juvenil;
  private long lucia;
  private long ainhoa;
  private long luciaMembership;
  private long juvenilPlayer;

  @BeforeEach
  void createTwoTeamsAndTheirCoach() {
    // Marta entrena el cadete femenino, con una menor con tutora y una adulta; el juvenil no
    var season =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2026-27', '2026-09-01', '2027-06-30', TRUE");
    cadete = team(season, "Cadete", "FEMALE");
    juvenil = team(season, "Juvenil", "FEMALE");
    var marta = person("Marta", "León Pérez", ADULT, "612 000 111");
    lucia = person("Lucía", "Martín Díaz", CHILD, null);
    ainhoa = person("Ainhoa", "Pérez Rojas", LocalDate.of(2004, 5, 2), "622 118 904");
    var ana = person("Ana", "Martín Rojas", ADULT, "612 345 678");
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'MOTHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        ana,
        lucia);
    luciaMembership = membership(cadete, lucia, "PLAYER", 1, "colocadora");
    membership(cadete, ainhoa, "PLAYER", 7, "opuesta");
    membership(cadete, marta, "COACH", null, null);
    var other = person("Daniela", "García Sosa", CHILD, null);
    juvenilPlayer = other;
    membership(juvenil, other, "PLAYER", 9, "central");
    coach = account("marta@correo.example", marta, Role.MEMBER, Role.COACH);
  }

  @Test
  void shouldShowMyRosterWithPrivateDataAndGuardians() throws Exception {
    mockMvc
        .perform(as(coach, get("/api/v1/teams/" + cadete + "/roster")))
        .andExpect(status().isOk())
        // primero los jugadores por dorsal y después los entrenadores
        .andExpect(jsonPath("$[*].person.firstName", contains("Lucía", "Ainhoa", "Marta")))
        .andExpect(jsonPath("$[0].membershipId").value(luciaMembership))
        .andExpect(jsonPath("$[0].person.lastName").value("Martín Díaz"))
        .andExpect(jsonPath("$[0].person.birthDate").value(CHILD.toString()))
        .andExpect(jsonPath("$[0].shirtNumber").value(1))
        .andExpect(jsonPath("$[0].position").value("colocadora"))
        .andExpect(jsonPath("$[0].guardians", hasSize(1)))
        .andExpect(jsonPath("$[0].guardians[0].fullName").value("Ana Martín Rojas"))
        .andExpect(jsonPath("$[0].guardians[0].relationship").value("MOTHER"))
        .andExpect(jsonPath("$[0].guardians[0].phone").value("612 345 678"))
        // una adulta lleva su teléfono y ningún tutor
        .andExpect(jsonPath("$[1].person.phone").value("622 118 904"))
        .andExpect(jsonPath("$[1].guardians", hasSize(0)))
        .andExpect(jsonPath("$[2].type").value("COACH"));
  }

  @Test
  void shouldChangeShirtNumberAndShowItInThePublicTeam() throws Exception {
    // A un dorsal libre: se ve en la ficha pública
    changeShirt(cadete, luciaMembership, 4)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.shirtNumber").value(4));
    mockMvc
        .perform(get("/api/v1/teams/" + cadete))
        .andExpect(jsonPath("$.players[?(@.person.id == " + lucia + ")].shirtNumber").value(4));

    // A uno ocupado: 409 en el campo, con quién lo lleva
    changeShirt(cadete, luciaMembership, 7)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errors[0].field").value("shirtNumber"))
        .andExpect(jsonPath("$.errors[0].message").value("El dorsal 7 ya lo lleva Ainhoa P."));
  }

  @Test
  void shouldRejectATeamICoachNot() throws Exception {
    mockMvc
        .perform(as(coach, get("/api/v1/teams/" + juvenil + "/roster")))
        .andExpect(status().isForbidden());
    var membership =
        jdbc.queryForObject(
            "SELECT id FROM team_memberships WHERE team_id = ?", Long.class, juvenil);
    changeShirt(juvenil, membership, 12).andExpect(status().isForbidden());
    mockMvc
        .perform(as(coach, get("/api/v1/teams/999999/roster")))
        .andExpect(status().isForbidden());

    // La coordinación ve cualquiera, y uno que no existe es 404
    var coordinator = account("coordinacion@correo.example", null, Role.COORDINATOR);
    mockMvc
        .perform(as(coordinator, get("/api/v1/teams/" + juvenil + "/roster")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)));
    mockMvc
        .perform(as(coordinator, get("/api/v1/teams/999999/roster")))
        .andExpect(status().isNotFound());

    // Un entrenador sin persona no entrena nada
    var withoutPerson = account("sin-persona@correo.example", null, Role.COACH);
    mockMvc
        .perform(as(withoutPerson, get("/api/v1/teams/" + cadete + "/roster")))
        .andExpect(status().isForbidden());
  }

  @Test
  void shouldChangePhotosAndCrestOnlyOfMyTeams() throws Exception {
    // La foto de una de sus jugadoras y el escudo de su equipo
    mockMvc
        .perform(as(coach, upload("/api/v1/people/" + ainhoa + "/photo")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.photoUrl").isNotEmpty());
    mockMvc
        .perform(as(coach, delete("/api/v1/people/" + ainhoa + "/photo")))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(as(coach, upload("/api/v1/teams/" + cadete + "/crest")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.crestUrl").isNotEmpty());
    mockMvc
        .perform(as(coach, delete("/api/v1/teams/" + cadete + "/crest")))
        .andExpect(status().isNoContent());

    // En otro equipo, 403
    mockMvc
        .perform(as(coach, upload("/api/v1/people/" + juvenilPlayer + "/photo")))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(as(coach, delete("/api/v1/people/" + juvenilPlayer + "/photo")))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(as(coach, upload("/api/v1/teams/" + juvenil + "/crest")))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(as(coach, delete("/api/v1/teams/" + juvenil + "/crest")))
        .andExpect(status().isForbidden());
  }

  private ResultActions changeShirt(long teamId, long membershipId, int shirtNumber)
      throws Exception {
    return mockMvc.perform(
        as(coach, patch("/api/v1/teams/" + teamId + "/roster/" + membershipId))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"shirtNumber\":" + shirtNumber + ",\"position\":\"receptora\"}"));
  }

  private static MockMultipartHttpServletRequestBuilder upload(String url) {
    return multipart(HttpMethod.PUT, url)
        .file(new MockMultipartFile("file", "foto.png", "image/png", PNG));
  }

  private long team(long seasonId, String category, String gender) {
    var categoryId =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = ? AND gender = ?",
            Long.class,
            category,
            gender);
    return insert(
        "teams",
        "season_id, category_id, name, own_club",
        seasonId + ", " + categoryId + ", 'Los Chicharros V.C.', TRUE");
  }

  private long membership(
      long teamId, long personId, String type, Integer shirtNumber, String position) {
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, shirt_number, position,"
            + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        teamId,
        personId,
        type,
        shirtNumber,
        position);
    return jdbc.queryForObject("SELECT MAX(id) FROM team_memberships", Long.class);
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

  /** Cabecera {@code Authorization} de una cuenta nueva, con persona o sin ella. */
  private String account(String email, Long personId, Role... roles) {
    var id = authTokens.createUser(email, null, true, roles);
    if (personId != null) {
      jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    }
    return authTokens.bearer(id, List.of(roles).stream().map(Role::name).toList());
  }

  private static <T extends AbstractMockHttpServletRequestBuilder<T>> T as(
      String token, T request) {
    return request.header(HttpHeaders.AUTHORIZATION, token);
  }
}
