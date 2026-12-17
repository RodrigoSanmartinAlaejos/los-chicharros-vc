package com.loschicharros.api.audit;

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
import com.loschicharros.api.support.AuthTokens;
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

/** Consultar el historial de cambios (issue #286, H43): orden, filtros, autor y permisos. */
class AuditLogIT extends AbstractIntegrationTest {

  private static final String AUDIT_LOG = "/api/v1/admin/audit-log";
  private static final String MATCHES = "/api/v1/matches";
  private static final String PLAYED = "2026-10-03T09:30:00Z";

  @Autowired private JdbcTemplate jdbc;

  private long season;
  private long cadeteFemenina;
  private long liga;
  private long chicharros;
  private long roque;
  private long marta;
  private String coordinator;
  private long first;
  private long second;

  @BeforeEach
  void recordThreeChanges() throws Exception {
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
    var jornada1 = matchday(1);
    var jornada2 = matchday(2);
    chicharros = team("Los Chicharros V.C.", true);
    roque = team("Roque Vóley", false);

    // Marta coordina y tiene persona; el administrador de los tests no
    jdbc.update(
        "INSERT INTO people (first_name, last_name, birth_date, image_consent, created_at,"
            + " updated_at) VALUES ('Marta', 'López Díaz', ?, TRUE, UTC_TIMESTAMP(6),"
            + " UTC_TIMESTAMP(6))",
        LocalDate.of(1980, 1, 15));
    marta = jdbc.queryForObject("SELECT MAX(id) FROM people", Long.class);
    var account = authTokens.createUser("marta@correo.example", null, true, Role.COORDINATOR);
    jdbc.update("UPDATE users SET person_id = ? WHERE id = ?", marta, account);
    coordinator = authTokens.bearer(account, List.of("COORDINATOR"));

    // 1. Marta introduce un 3-1; 2. el administrador registra una incomparecencia en otro
    // partido; 3. el administrador aplaza el primero
    first = match(jornada1);
    second = match(jornada2);
    mockMvc
        .perform(
            put(MATCHES + "/" + first + "/result")
                .header(HttpHeaders.AUTHORIZATION, coordinator)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"sets\":[{\"number\":1,\"homePoints\":25,\"awayPoints\":20},"
                        + "{\"number\":2,\"homePoints\":23,\"awayPoints\":25},"
                        + "{\"number\":3,\"homePoints\":25,\"awayPoints\":18},"
                        + "{\"number\":4,\"homePoints\":25,\"awayPoints\":22}]}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            admin(post(MATCHES + "/" + second + "/forfeit"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"forfeitedTeamId\":" + roque + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            admin(patch(MATCHES + "/" + first))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"POSTPONED\"}"))
        .andExpect(status().isOk());
  }

  @Test
  void shouldListTheChangesFromNewestToOldestWithWhatAndWho() throws Exception {
    auditLog("")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(
            jsonPath(
                "$.content[*].action",
                contains("RESULT_CORRECTED", "FORFEIT_RECORDED", "RESULT_ENTERED")))
        .andExpect(
            jsonPath("$.content[2].summary")
                .value("Cadete F. · Los Chicharros V.C. - Roque Vóley · jornada 1"))
        .andExpect(jsonPath("$.content[2].entityType").value("MATCH"))
        .andExpect(jsonPath("$.content[2].entityId").value(first))
        .andExpect(jsonPath("$.content[2].changedBy").value("Marta L."))
        .andExpect(jsonPath("$.content[2].oldValue").isEmpty())
        .andExpect(jsonPath("$.content[2].newValue.homeSets").value(3))
        .andExpect(jsonPath("$.content[2].newValue.sets", hasSize(4)))
        // Una cuenta sin persona sale con su email
        .andExpect(jsonPath("$.content[1].changedBy").value(AuthTokens.ADMIN_EMAIL))
        .andExpect(jsonPath("$.content[1].newValue.forfeitedTeamId").value(roque))
        .andExpect(jsonPath("$.content[0].oldValue.status").value("FINISHED"))
        .andExpect(jsonPath("$.content[0].newValue.status").value("POSTPONED"));
  }

  @Test
  void shouldFilterByMatchAndByAction() throws Exception {
    auditLog("?entityType=MATCH&entityId=" + first)
        .andExpect(jsonPath("$.content[*].action", contains("RESULT_CORRECTED", "RESULT_ENTERED")));
    auditLog("?action=FORFEIT_RECORDED")
        .andExpect(jsonPath("$.content[*].entityId", contains((int) second)));
    auditLog("?size=1&page=1")
        .andExpect(jsonPath("$.content[*].action", contains("FORFEIT_RECORDED")))
        .andExpect(jsonPath("$.totalPages").value(3));
    auditLog("?action=NOPE").andExpect(status().isBadRequest());
  }

  @Test
  void shouldKeepTheHistoryOfAnonymizedPeopleAndDeletedMatches() throws Exception {
    // Marta pide que borren sus datos (H37) y el segundo partido se borra
    jdbc.update(
        "UPDATE people SET first_name = 'Persona eliminada', last_name = '' WHERE id = ?", marta);
    mockMvc.perform(admin(delete(MATCHES + "/" + second))).andExpect(status().isNoContent());

    auditLog("")
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.content[2].changedBy").value("Persona eliminada"))
        .andExpect(jsonPath("$.content[1].summary").value("Partido borrado"));
  }

  @Test
  void shouldOnlyBeOfTheAdmin() throws Exception {
    mockMvc
        .perform(get(AUDIT_LOG).header(HttpHeaders.AUTHORIZATION, coordinator))
        .andExpect(status().isForbidden());
    mockMvc.perform(get(AUDIT_LOG)).andExpect(status().isUnauthorized());
  }

  private ResultActions auditLog(String query) throws Exception {
    return mockMvc.perform(admin(get(AUDIT_LOG + query)));
  }

  private long match(long matchdayId) throws Exception {
    return id(
        mockMvc.perform(
            admin(post(MATCHES))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"matchdayId\":%d,\"homeTeamId\":%d,\"awayTeamId\":%d,\"startsAt\":\"%s\"}"
                        .formatted(matchdayId, chicharros, roque, PLAYED))));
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

  private static long id(ResultActions result) throws Exception {
    var body =
        result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, authTokens.admin());
  }
}
