package com.loschicharros.api.me;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Mis menores (H32, #196): el primer «solo lo suyo». Lleva un menor propio y uno ajeno, lo que
 * {@code ContractRolesIT} deja fuera: no basta con el rol, el servicio comprueba la tutela.
 */
class DependantIT extends AbstractIntegrationTest {

  private static final LocalDate ADULT = LocalDate.of(1985, 3, 14);
  private static final LocalDate CHILD = LocalDate.now().minusYears(12);
  private static final String PHOTO = "/api/images/people/persona-nerea.jpg";

  @Autowired private JdbcTemplate jdbc;

  private String eduardo;
  private long nerea;
  private long hugo;
  private long infantil;

  @BeforeEach
  void createTwoGuardiansWithTheirMinors() {
    // Eduardo es padre de Nerea, que juega en el infantil con foto y consentimiento; Rosa es
    // madre de Hugo, que no es de Eduardo
    var season =
        insert(
            "seasons",
            "name, start_date, end_date, active",
            "'2026-27', '2026-09-01', '2027-06-30', TRUE");
    var category =
        jdbc.queryForObject(
            "SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE'", Long.class);
    infantil =
        insert(
            "teams",
            "season_id, category_id, name, own_club",
            season + ", " + category + ", 'Los Chicharros V.C.', TRUE");
    var father = person("Eduardo", "García Linares", ADULT);
    nerea = person("Nerea", "García Delgado", CHILD);
    jdbc.update(
        "UPDATE people SET photo_url = ?, image_consent = TRUE, phone = '612 345 678'"
            + " WHERE id = ?",
        PHOTO,
        nerea);
    var coach = person("Marta", "León Pérez", ADULT);
    membership(infantil, nerea, "PLAYER", 1, "Colocadora");
    membership(infantil, coach, "COACH", null, null);
    guardianship(father, nerea, "FATHER");
    eduardo = account("eduardo@correo.example", father, Role.MEMBER, Role.GUARDIAN);

    var mother = person("Rosa", "Delgado Mesa", ADULT);
    hugo = person("Hugo", "Martín Delgado", CHILD);
    guardianship(mother, hugo, "MOTHER");
    account("rosa@correo.example", mother, Role.GUARDIAN);
  }

  @Test
  void shouldShowMyMinorsWithTheirTeamsAndConsent() throws Exception {
    mockMvc
        .perform(as(eduardo, get("/api/v1/me/dependants")))
        .andExpect(status().isOk())
        // el de otra tutora no sale
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id").value(nerea))
        .andExpect(jsonPath("$[0].firstName").value("Nerea"))
        .andExpect(jsonPath("$[0].birthDate").value(CHILD.toString()))
        .andExpect(jsonPath("$[0].phone").value("612 345 678"))
        .andExpect(jsonPath("$[0].imageConsent").value(true))
        .andExpect(jsonPath("$[0].relationship").value("FATHER"))
        .andExpect(jsonPath("$[0].teams[0].team.id").value(infantil))
        .andExpect(jsonPath("$[0].teams[0].team.category.name").value("Infantil"))
        .andExpect(jsonPath("$[0].teams[0].shirtNumber").value(1))
        .andExpect(jsonPath("$[0].teams[0].position").value("Colocadora"))
        .andExpect(jsonPath("$[0].teams[0].coaches[*].displayName", contains("Marta L.")));
  }

  @Test
  void shouldHidePublicPhotoWhenConsentIsWithdrawn() throws Exception {
    // Dado: la plantilla pública enseña su foto
    mockMvc
        .perform(get("/api/v1/teams/" + infantil))
        .andExpect(jsonPath("$.players[0].person.photoUrl").value(PHOTO));

    // Cuando el padre retira el consentimiento y cambia el teléfono
    update(eduardo, nerea, "{\"phone\":\" +34 622 111 222 \",\"imageConsent\":false}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.imageConsent").value(false))
        .andExpect(jsonPath("$.phone").value("+34 622 111 222"))
        .andExpect(jsonPath("$.teams", hasSize(1)));

    // Entonces la web pública ya no la da: enseña el avatar genérico
    mockMvc
        .perform(get("/api/v1/teams/" + infantil))
        .andExpect(jsonPath("$.players[0].person.photoUrl").isEmpty());
    // la foto se queda guardada por si vuelve a darlo
    assertThat(
            jdbc.queryForObject("SELECT photo_url FROM people WHERE id = ?", String.class, nerea))
        .isEqualTo(PHOTO);
  }

  @Test
  void shouldAnswerNotFoundForAMinorThatIsNotMine() throws Exception {
    // El menor de otra tutora existe, pero para Eduardo es como si no
    update(eduardo, hugo, "{\"imageConsent\":true}")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("No existe persona con id " + hugo));
    update(eduardo, 999999L, "{\"imageConsent\":true}").andExpect(status().isNotFound());
    assertThat(
            jdbc.queryForObject(
                "SELECT image_consent FROM people WHERE id = ?", Boolean.class, hugo))
        .isFalse();

    // Un menor borrado tampoco es suyo ya
    jdbc.update("UPDATE people SET deleted_at = UTC_TIMESTAMP(6) WHERE id = ?", nerea);
    update(eduardo, nerea, "{\"imageConsent\":true}").andExpect(status().isNotFound());
    mockMvc.perform(as(eduardo, get("/api/v1/me/dependants"))).andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void shouldRejectAccountsWithoutTheRoleAndBadData() throws Exception {
    // Un socio sin tutelas: 403 por el rol
    var lucas = account("lucas@correo.example", person("Lucas", "Díaz Alonso", ADULT), Role.MEMBER);
    mockMvc.perform(as(lucas, get("/api/v1/me/dependants"))).andExpect(status().isForbidden());
    update(lucas, nerea, "{\"imageConsent\":false}").andExpect(status().isForbidden());

    // Datos mal: 400 en el campo
    update(eduardo, nerea, "{\"phone\":\"612-345\",\"imageConsent\":false}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("phone"));
    update(eduardo, nerea, "{\"phone\":null}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("imageConsent"));
    mockMvc.perform(get("/api/v1/me/dependants")).andExpect(status().isUnauthorized());
  }

  private ResultActions update(String token, long minorId, String body) throws Exception {
    return mockMvc.perform(
        as(token, put("/api/v1/me/dependants/" + minorId))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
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

  private long person(String firstName, String lastName, LocalDate birthDate) {
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES (?, ?, ?, FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        firstName,
        lastName,
        birthDate);
    return jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
  }

  private void membership(
      long teamId, long personId, String type, Integer shirtNumber, String position) {
    jdbc.update(
        "INSERT INTO team_memberships (team_id, person_id, type, shirt_number, position,"
            + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        teamId,
        personId,
        type,
        shirtNumber,
        position);
  }

  private void guardianship(long guardianId, long minorId, String relationship) {
    jdbc.update(
        "INSERT INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)"
            + " VALUES (?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
        guardianId,
        minorId,
        relationship);
  }

  /** Cabecera {@code Authorization} de una cuenta nueva de esa persona. */
  private String account(String email, long personId, Role... roles) {
    var id = authTokens.createUser(email, null, true, roles);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    return authTokens.bearer(id, List.of(roles).stream().map(Role::name).toList());
  }

  private static MockHttpServletRequestBuilder as(
      String token, MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, token);
  }
}
