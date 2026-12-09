package com.loschicharros.api.people;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import java.time.LocalDate;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Registrar y quitar tutores de un menor, y el rol {@code GUARDIAN} que sale de ellos (H31, #195).
 */
class GuardianshipIT extends AbstractIntegrationTest {

  private static final LocalDate ADULT = LocalDate.of(1985, 3, 14);
  private static final LocalDate CHILD = LocalDate.now().minusYears(12);

  @Autowired private JdbcTemplate jdbc;

  private String coordinator;

  @BeforeEach
  void signInAsCoordinator() {
    var id = authTokens.createUser("coordinacion@club.example", null, true, Role.COORDINATOR);
    coordinator = authTokens.bearer(id, List.of(Role.COORDINATOR.name()));
  }

  @Test
  void shouldRegisterGuardianAndGiveTheAccountTheRole() throws Exception {
    // Dado: un menor sin tutores y una madre con cuenta de socia
    var minor = person("Nerea", "García Delgado", CHILD);
    var mother = person("Rosa", "Delgado Mesa", ADULT);
    var account = account("rosa@correo.example", mother, Role.MEMBER);
    mockMvc
        .perform(guardians(minor))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));

    // Cuando
    add(minor, mother, "MOTHER")
        .andExpect(status().isCreated())
        .andExpect(
            header()
                .string(
                    "Location",
                    Matchers.matchesPattern(".*/api/v1/people/" + minor + "/guardians/\\d+")))
        .andExpect(jsonPath("$.guardian.id").value(mother))
        .andExpect(jsonPath("$.guardian.firstName").value("Rosa"))
        .andExpect(jsonPath("$.relationship").value("MOTHER"))
        .andExpect(jsonPath("$.hasAccount").value(true));

    // Entonces: la tutela está guardada y la cuenta es tutora
    mockMvc
        .perform(guardians(minor))
        .andExpect(jsonPath("$[*].guardian.lastName", contains("Delgado Mesa")))
        .andExpect(jsonPath("$[0].hasAccount").value(true));
    assertThat(rolesOf(account)).containsExactly("GUARDIAN", "MEMBER");

    // Un tutor sin cuenta también se guarda
    var father = person("Eduardo", "García Linares", ADULT);
    add(minor, father, "FATHER")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.hasAccount").value(false));
    mockMvc
        .perform(guardians(minor))
        .andExpect(jsonPath("$[*].relationship", contains("MOTHER", "FATHER")));
  }

  @Test
  void shouldRejectMinorAsGuardianAndAdultAsWard() throws Exception {
    var minor = person("Nerea", "García Delgado", CHILD);
    var otherMinor = person("Atteneri", "García Díaz", CHILD.minusYears(3));
    var adult = person("Rosa", "Delgado Mesa", ADULT);
    var undated = person("Raúl", "Cabrera Reyes", null);

    // Otro menor como tutor: 400 en el campo
    add(minor, otherMinor, "LEGAL_GUARDIAN")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("guardianId"))
        .andExpect(jsonPath("$.errors[0].message", Matchers.containsString("es menor de edad")));
    // Un adulto en la ruta, sin fecha o un tutor que no existe: también 400
    add(adult, person("Ana", "Martín Rodríguez", ADULT), "MOTHER")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].message", Matchers.containsString("mayor de edad")));
    add(minor, undated, "FATHER")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("guardianId"));
    add(undated, adult, "FATHER").andExpect(status().isBadRequest());
    add(minor, 999999L, "FATHER").andExpect(status().isBadRequest());
    // Sin relación o con una que no existe: 400
    mockMvc
        .perform(
            json(post("/api/v1/people/" + minor + "/guardians"), "{\"guardianId\":" + adult + "}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("relationship"));
    add(minor, adult, "ABUELA").andExpect(status().isBadRequest());
    // Un menor que no existe: 404
    add(999999L, adult, "MOTHER").andExpect(status().isNotFound());
    mockMvc.perform(guardians(999999L)).andExpect(status().isNotFound());

    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM guardianships", Long.class)).isZero();
  }

  @Test
  void shouldRejectTheSameGuardianshipTwice() throws Exception {
    var minor = person("Nerea", "García Delgado", CHILD);
    var mother = person("Rosa", "Delgado Mesa", ADULT);
    add(minor, mother, "MOTHER").andExpect(status().isCreated());

    add(minor, mother, "LEGAL_GUARDIAN")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errors[0].field").value("guardianId"));
    mockMvc.perform(guardians(minor)).andExpect(jsonPath("$", hasSize(1)));
  }

  @Test
  void shouldRemoveTheRoleOnlyWithTheLastGuardianship() throws Exception {
    // Dado: un padre con cuenta, tutor de dos menores
    var father = person("Eduardo", "García Linares", ADULT);
    var account = account("eduardo@correo.example", father, Role.MEMBER);
    var nerea = person("Nerea", "García Delgado", CHILD);
    var atteneri = person("Atteneri", "García Díaz", CHILD.minusYears(3));
    var first = idOf(add(nerea, father, "FATHER"));
    var second = idOf(add(atteneri, father, "FATHER"));

    // Cuando quito una, le queda la otra: sigue siendo tutor
    mockMvc.perform(remove(nerea, first)).andExpect(status().isNoContent());
    assertThat(rolesOf(account)).containsExactly("GUARDIAN", "MEMBER");
    mockMvc.perform(guardians(nerea)).andExpect(jsonPath("$", hasSize(0)));

    // Una tutela de otro menor no se quita desde este: 404
    mockMvc.perform(remove(nerea, second)).andExpect(status().isNotFound());

    // Cuando quito la última, pierde el rol
    mockMvc.perform(remove(atteneri, second)).andExpect(status().isNoContent());
    assertThat(rolesOf(account)).containsExactly("MEMBER");
    mockMvc.perform(remove(atteneri, second)).andExpect(status().isNotFound());
  }

  @Test
  void shouldRemoveTheRoleWhenTheOnlyMinorIsDeleted() throws Exception {
    var mother = person("Rosa", "Delgado Mesa", ADULT);
    var account = account("rosa@correo.example", mother, Role.MEMBER);
    var minor = person("Nerea", "García Delgado", CHILD);
    add(minor, mother, "MOTHER").andExpect(status().isCreated());

    mockMvc
        .perform(delete("/api/v1/people/" + minor).header(HttpHeaders.AUTHORIZATION, coordinator))
        .andExpect(status().isNoContent());

    // La tutela se queda para el historial, pero ya no cuenta
    assertThat(rolesOf(account)).containsExactly("MEMBER");
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM guardianships", Long.class)).isOne();
  }

  @Test
  void shouldCreateTheAccountOfAGuardianWithTheRole() throws Exception {
    // Dado: una madre sin cuenta que ya es tutora
    var minor = person("Nerea", "García Delgado", CHILD);
    var mother = person("Rosa", "Delgado Mesa", ADULT);
    add(minor, mother, "MOTHER").andExpect(status().isCreated());

    // Cuando el administrador le crea la cuenta (H22), nace con GUARDIAN
    mockMvc
        .perform(
            post("/api/v1/admin/users")
                .header(HttpHeaders.AUTHORIZATION, authTokens.admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"personId\":"
                        + mother
                        + ",\"email\":\"rosa@correo.example\",\"roles\":[\"MEMBER\"]}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.roles", contains("MEMBER", "GUARDIAN")));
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

  private long account(String email, long personId, Role... roles) {
    var id = authTokens.createUser(email, null, true, roles);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", personId, id);
    return id;
  }

  private List<String> rolesOf(long id) {
    return jdbc.queryForList(
        "SELECT role FROM user_roles WHERE user_id = ? ORDER BY role", String.class, id);
  }

  private ResultActions add(long minorId, long guardianId, String relationship) throws Exception {
    return mockMvc.perform(
        json(
            post("/api/v1/people/" + minorId + "/guardians"),
            "{\"guardianId\":" + guardianId + ",\"relationship\":\"" + relationship + "\"}"));
  }

  private MockHttpServletRequestBuilder guardians(long minorId) {
    return get("/api/v1/people/" + minorId + "/guardians")
        .header(HttpHeaders.AUTHORIZATION, coordinator);
  }

  private MockHttpServletRequestBuilder remove(long minorId, long guardianshipId) {
    return delete("/api/v1/people/" + minorId + "/guardians/" + guardianshipId)
        .header(HttpHeaders.AUTHORIZATION, coordinator);
  }

  private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
    return request
        .header(HttpHeaders.AUTHORIZATION, coordinator)
        .contentType(MediaType.APPLICATION_JSON)
        .content(body);
  }

  private static long idOf(ResultActions result) throws Exception {
    var body =
        result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }
}
