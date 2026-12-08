package com.loschicharros.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Cada rol de gestión trabaja solo en lo suyo (H28, #192): comunicación en noticias, el coordinador
 * en personas, equipos y competición, y el tesorero todavía en nada de la fase 1. La comprobación
 * de cada operación contra el contrato la hace {@code ContractRolesIT} (T19).
 */
class PanelRolesIT extends AbstractIntegrationTest {

  private static final String PASSWORD = "contrasena-de-los-tests";

  @Autowired private JdbcTemplate jdbc;

  @Test
  void shouldLetCommunicationsCreatePublishAndRetireNews() throws Exception {
    var communications = token("comunicacion@loschicharros.test", Role.COMMUNICATIONS);

    // Crea un borrador, lo ve entre los borradores y lo publica
    var body =
        mockMvc
            .perform(
                with(post("/api/v1/news"), communications)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"title\":\"Horarios de Navidad\",\"summary\":\"Resumen\","
                            + "\"type\":\"EVENT\",\"content\":\"Texto\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long id = ((Number) JsonPath.read(body, "$.id")).longValue();
    mockMvc
        .perform(with(get("/api/v1/news").param("status", "draft"), communications))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(id));
    mockMvc
        .perform(
            with(patch("/api/v1/news/" + id), communications)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"publishedAt\":\"2026-11-14T10:00:00Z\"}"))
        .andExpect(status().isOk());

    // y la retira
    mockMvc
        .perform(with(delete("/api/v1/news/" + id), communications))
        .andExpect(status().isNoContent());
  }

  @Test
  void shouldForbidCommunicationsEverythingButNewsAndImages() throws Exception {
    var communications = token("comunicacion@loschicharros.test", Role.COMMUNICATIONS);

    mockMvc
        .perform(
            with(post("/api/v1/matches"), communications)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isForbidden());
    mockMvc.perform(with(get("/api/v1/people"), communications)).andExpect(status().isForbidden());
    mockMvc
        .perform(with(delete("/api/v1/teams/999999"), communications))
        .andExpect(status().isForbidden());

    // La foto de una persona y el escudo de un equipo, sí (aquí no existen: 404)
    mockMvc
        .perform(with(delete("/api/v1/people/999999/photo"), communications))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(with(delete("/api/v1/teams/999999/crest"), communications))
        .andExpect(status().isNotFound());
  }

  @Test
  void shouldLetCoordinatorManagePeopleTeamsAndMatchesButNotConfiguration() throws Exception {
    var coordinator = token("coordina@loschicharros.test", Role.COORDINATOR);

    mockMvc
        .perform(
            with(post("/api/v1/people"), coordinator)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"Lucía\",\"lastName\":\"Marrero\"}"))
        .andExpect(status().isCreated());
    mockMvc.perform(with(get("/api/v1/people"), coordinator)).andExpect(status().isOk());
    mockMvc
        .perform(with(delete("/api/v1/teams/999999"), coordinator))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(with(delete("/api/v1/matches/999999"), coordinator))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(with(delete("/api/v1/competitions/999999"), coordinator))
        .andExpect(status().isNotFound());

    // Configuración, clasificación a mano, usuarios y noticias: no
    mockMvc
        .perform(
            with(post("/api/v1/seasons"), coordinator)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"2027-28\",\"startDate\":\"2027-09-01\","
                        + "\"endDate\":\"2028-06-30\"}"))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(with(delete("/api/v1/venues/999999"), coordinator))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(with(get("/api/v1/admin/users"), coordinator))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(with(get("/api/v1/news").param("status", "draft"), coordinator))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(with(delete("/api/v1/news/999999"), coordinator))
        .andExpect(status().isForbidden());
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM seasons", Integer.class)).isZero();
  }

  @Test
  void shouldForbidTreasurerEverythingFromPhaseOne() throws Exception {
    var treasurer = token("tesoreria@loschicharros.test", Role.TREASURER);

    for (var request :
        List.of(
            get("/api/v1/people"),
            delete("/api/v1/teams/999999"),
            delete("/api/v1/matches/999999"),
            delete("/api/v1/news/999999"),
            delete("/api/v1/people/999999/photo"),
            delete("/api/v1/seasons/999999"),
            get("/api/v1/admin/users"))) {
      mockMvc.perform(with(request, treasurer)).andExpect(status().isForbidden());
    }
    // Sí entra en lo de cualquier cuenta
    mockMvc.perform(with(get("/api/v1/me"), treasurer)).andExpect(status().isOk());
  }

  private String token(String email, Role role) {
    var id = authTokens.createUser(email, PASSWORD, true, role);
    return authTokens.bearer(id, List.of(role.name()));
  }

  private static MockHttpServletRequestBuilder with(
      MockHttpServletRequestBuilder request, String token) {
    return request.header(HttpHeaders.AUTHORIZATION, token);
  }
}
