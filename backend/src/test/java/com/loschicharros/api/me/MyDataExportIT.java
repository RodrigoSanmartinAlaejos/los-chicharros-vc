package com.loschicharros.api.me;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Exportar mis datos (H36, #200, RNF-20): mi cuenta, mis pertenencias y las de mis menores de todas
 * las temporadas, mis menores y mis avisos; nunca la contraseña, los tokens ni a otras personas.
 */
class MyDataExportIT extends AbstractIntegrationTest {

  private static final LocalDate ADULT = LocalDate.of(1985, 3, 14);
  private static final LocalDate CHILD = LocalDate.now().minusYears(15);
  private static final String URL = "/api/v1/me/export";

  @Autowired private JdbcTemplate jdbc;

  private String guardian;
  private String withoutPerson;

  @BeforeEach
  void createAGuardianWithAMinorInTwoSeasons() throws Exception {
    // Ana (tutora) entrena al Cadete; su hija Lucía juega en el Cadete y jugó en el Infantil.
    // Daniela, del mismo equipo, no es suya
    var season =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2026-27', '2026-09-01', '2027-06-30', TRUE");
    var old =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2025-26', '2025-09-01', '2026-06-30', FALSE");
    var cadete = team(season, "Cadete");
    var lastYear = team(old, "Infantil");
    var ana = person("Ana", "Martín Rojas", ADULT);
    var lucia = person("Lucía", "Martín Díaz", CHILD);
    var daniela = person("Daniela", "García Sosa", CHILD);
    jdbc.update("UPDATE people SET phone = '612345678' WHERE id = ?", daniela);
    membership(cadete, ana, "COACH", null);
    membership(cadete, lucia, "PLAYER", 7);
    membership(cadete, daniela, "PLAYER", 9);
    membership(lastYear, lucia, "PLAYER", 4);
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, 'MOTHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        ana,
        lucia);
    guardian = account("ana@correo.example", ana, Role.MEMBER, Role.COACH, Role.GUARDIAN);
    withoutPerson = account("sin-persona@correo.example", null, Role.COORDINATOR);
    // Con contraseña, para que puedan entrar (la de Ana no debe salir en el fichero)
    jdbc.update("UPDATE users SET password_hash = '$2a$10$secreto'");

    publish(withoutPerson, "\"audience\":\"CLUB\"", "Asamblea");
    publish(withoutPerson, "\"audience\":\"PERSON\",\"recipientId\":" + lucia, "Para Lucía");
    publish(withoutPerson, "\"audience\":\"PERSON\",\"recipientId\":" + daniela, "Para Daniela");
  }

  @Test
  void shouldExportMyDataAndMyMinorsAsAFile() throws Exception {
    mockMvc
        .perform(get(URL).header(HttpHeaders.AUTHORIZATION, guardian))
        .andExpect(status().isOk())
        .andExpect(
            header()
                .string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mis-datos.json\""))
        .andExpect(jsonPath("$.exportedAt").exists())
        .andExpect(jsonPath("$.account.email").value("ana@correo.example"))
        .andExpect(jsonPath("$.account.person.firstName").value("Ana"))
        // Todas las temporadas: la actual primero, mías antes que las de mi hija
        .andExpect(jsonPath("$.memberships[*].season", contains("2026-27", "2026-27", "2025-26")))
        .andExpect(jsonPath("$.memberships[0].mine").value(true))
        .andExpect(jsonPath("$.memberships[0].type").value("COACH"))
        .andExpect(jsonPath("$.memberships[1].person.displayName").value("Lucía M."))
        .andExpect(jsonPath("$.memberships[1].shirtNumber").value(7))
        .andExpect(jsonPath("$.memberships[2].shirtNumber").value(4))
        .andExpect(jsonPath("$.dependants", hasSize(1)))
        .andExpect(jsonPath("$.dependants[0].firstName").value("Lucía"))
        .andExpect(jsonPath("$.dependants[0].relationship").value("MOTHER"))
        .andExpect(jsonPath("$.announcements[*].title", contains("Para Lucía", "Asamblea")));
  }

  @Test
  void shouldLeaveOutSecretsAndOtherPeople() throws Exception {
    var json =
        mockMvc
            .perform(get(URL).header(HttpHeaders.AUTHORIZATION, guardian))
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(json.toLowerCase())
        .doesNotContain("password", "hash", "token", "secreto")
        .doesNotContain("daniela", "garcía", "612345678");
  }

  @Test
  void shouldGiveOnlyTheAccountAndTheClubWithoutPersonAnd401WithoutSession() throws Exception {
    mockMvc
        .perform(get(URL).header(HttpHeaders.AUTHORIZATION, withoutPerson))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.account.person").doesNotExist())
        .andExpect(jsonPath("$.memberships", hasSize(0)))
        .andExpect(jsonPath("$.dependants", hasSize(0)))
        .andExpect(jsonPath("$.announcements[*].title", contains("Asamblea")));
    mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
  }

  private void publish(String token, String audience, String title) throws Exception {
    mockMvc
        .perform(
            post("/api/v1/announcements")
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + audience + ",\"title\":\"" + title + "\",\"body\":\"Texto\"}"))
        .andExpect(status().isCreated());
  }

  private long team(long seasonId, String category) {
    var categoryId =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = ? AND gender = 'FEMALE'", Long.class, category);
    return insert(
        "teams",
        "season_id, category_id, name, own_club",
        seasonId + ", " + categoryId + ", 'Los Chicharros V.C.', TRUE");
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

  private long person(String firstName, String lastName, LocalDate birthDate) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, ?, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName,
        birthDate);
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

  private String account(String email, Long personId, Role... roles) {
    var id = authTokens.createUser(email, null, true, roles);
    if (personId != null) {
      jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    }
    return authTokens.bearer(id, List.of(roles).stream().map(Role::name).toList());
  }
}
