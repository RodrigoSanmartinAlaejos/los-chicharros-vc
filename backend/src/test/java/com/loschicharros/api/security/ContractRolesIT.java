package com.loschicharros.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicContainer.dynamicContainer;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.TestFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.yaml.snakeyaml.Yaml;

/**
 * Cada fila de la matriz de permisos, comprobada desde el contrato (T19, #217; RNF-12). Para cada
 * operación del contrato con {@code bearerAuth} que ya existe en el código, llama sin sesión y con
 * una cuenta de cada rol:
 *
 * <ul>
 *   <li>sin sesión, 401;
 *   <li>los roles de {@code x-roles} (todos, si la operación no tiene {@code x-roles}), ni 401 ni
 *       403 ni un error del servidor;
 *   <li>el resto, 403.
 * </ul>
 *
 * <p>Los roles de {@code x-own-roles} («solo lo suyo») no entran aquí: cada historia que los
 * implementa (H32, H33, H34) añade su test con un registro propio y uno ajeno. Los ids de la ruta
 * no existen, así que nada se toca, y el cuerpo es {@code {}}: desde H28 el permiso se comprueba
 * antes que el cuerpo ({@link AuthorizeBeforeBindingInterceptor}). Que cada operación del código
 * esté en el contrato lo comprueba {@code OpenApiIT}.
 */
class ContractRolesIT extends AbstractIntegrationTest {

  private static final Logger log = LoggerFactory.getLogger(ContractRolesIT.class);
  private static final Path CONTRACT = Path.of("../docs/05-api/openapi-fase-2.yaml");
  private static final String PREFIX = "/api/v1";
  private static final String PASSWORD = "contrasena-de-los-tests";
  private static final Set<String> METHODS = Set.of("get", "post", "put", "patch", "delete");

  /**
   * Operaciones con un caso aparte. {@code GET /news} es pública para las noticias publicadas: el
   * token solo hace falta para ver los borradores, así que se pide {@code status=all}, y sin sesión
   * da 403 (no hay a quién pedirle que entre: la lista pública sí funciona).
   */
  private static final Map<String, Special> SPECIAL =
      Map.of("GET /news", new Special("status=all", 403));

  @TestFactory
  Stream<DynamicNode> shouldApplyContractRolesToEveryOperation() throws Exception {
    var implemented = implementedOperations();
    var operations = new ArrayList<Operation>();
    var pending = 0;
    for (var operation : securedOperations()) {
      if (implemented.contains(operation.name())) {
        operations.add(operation);
      } else {
        pending++;
      }
    }
    log.info(
        "Permisos del contrato: {} operaciones con sesión comprobadas; {} aún sin código",
        operations.size(),
        pending);
    assertThat(operations).as("operaciones con sesión ya implementadas").hasSizeGreaterThan(40);

    var tokens = tokensForEveryRole();
    return operations.stream()
        .map(operation -> dynamicContainer(operation.name(), checks(operation, tokens)));
  }

  private Stream<DynamicNode> checks(Operation operation, Map<Role, String> tokens) {
    var special = SPECIAL.get(operation.name());
    var withoutSession = special == null ? 401 : special.withoutSession();
    var nodes = new ArrayList<DynamicNode>();
    nodes.add(
        dynamicTest(
            "sin sesión → " + withoutSession,
            () -> assertThat(call(operation, null)).isEqualTo(withoutSession)));
    for (var role : Role.values()) {
      if (operation.ownRoles().contains(role)) {
        continue;
      }
      if (operation.roles().contains(role)) {
        nodes.add(
            dynamicTest(
                role + " → con permiso",
                () ->
                    assertThat(call(operation, tokens.get(role)))
                        .as("%s con %s", operation.name(), role)
                        .isNotIn(401, 403)
                        .isLessThan(500)));
      } else {
        nodes.add(
            dynamicTest(
                role + " → 403",
                () ->
                    assertThat(call(operation, tokens.get(role)))
                        .as("%s con %s", operation.name(), role)
                        .isEqualTo(403)));
      }
    }
    return nodes.stream();
  }

  private int call(Operation operation, String token) throws Exception {
    var special = SPECIAL.get(operation.name());
    var uri = PREFIX + operation.concretePath();
    if (special != null) {
      uri += "?" + special.query();
    }
    AbstractMockHttpServletRequestBuilder<?> request;
    if (operation.multipart()) {
      request = multipart(HttpMethod.valueOf(operation.method()), uri);
    } else {
      var json = request(HttpMethod.valueOf(operation.method()), uri);
      if (operation.hasBody()) {
        json.contentType(MediaType.APPLICATION_JSON).content("{}");
      }
      request = json;
    }
    if (token != null) {
      request.header(HttpHeaders.AUTHORIZATION, token);
    }
    return mockMvc.perform(request).andReturn().getResponse().getStatus();
  }

  /** Una cuenta activa de cada rol, con su token, creadas una vez para todas las operaciones. */
  private Map<Role, String> tokensForEveryRole() {
    var tokens = new EnumMap<Role, String>(Role.class);
    for (var role : Role.values()) {
      var email = role.name().toLowerCase() + "@contrato.test";
      var id = authTokens.createUser(email, PASSWORD, true, role);
      tokens.put(role, authTokens.bearer(id, List.of(role.name())));
    }
    return tokens;
  }

  /** «GET /people/{id}» de cada operación que genera springdoc, es decir, de las que existen. */
  private Set<String> implementedOperations() throws Exception {
    var json = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
    Map<String, Object> paths = JsonPath.read(json, "$.paths");
    var names = new java.util.TreeSet<String>();
    paths.forEach((path, operations) ->
        asMap(operations).keySet().stream()
            .filter(METHODS::contains)
            .forEach(
                method -> names.add(method.toUpperCase() + " " + path.substring(PREFIX.length()))));
    return names;
  }

  /** Operaciones del contrato con {@code bearerAuth}, salvo las de {@code /auth} (cookie). */
  private static List<Operation> securedOperations() throws IOException {
    Map<String, Object> contract;
    try (Reader reader = Files.newBufferedReader(CONTRACT)) {
      contract = new Yaml().load(reader);
    }
    var operations = new ArrayList<Operation>();
    asMap(contract.get("paths"))
        .forEach((path, pathItem) ->
            asMap(pathItem)
                .forEach((method, value) -> {
                  if (!METHODS.contains(method) || path.startsWith("/auth/")) {
                    return;
                  }
                  var operation = asMap(value);
                  if (!usesBearer(operation)) {
                    return;
                  }
                  operations.add(
                      new Operation(
                          method.toUpperCase(),
                          path,
                          rolesOf(operation.get("x-roles"), true),
                          rolesOf(operation.get("x-own-roles"), false),
                          operation.get("requestBody") != null,
                          isMultipart(operation)));
                }));
    return operations;
  }

  private static boolean usesBearer(Map<String, Object> operation) {
    if (!(operation.get("security") instanceof List<?> requirements)) {
      return false;
    }
    return requirements.stream().anyMatch(r -> asMap(r).containsKey("bearerAuth"));
  }

  /** Los roles de la lista; sin lista, todos ({@code allIfMissing}) o ninguno. */
  private static Set<Role> rolesOf(Object value, boolean allIfMissing) {
    if (!(value instanceof List<?> names)) {
      return allIfMissing ? EnumSet.allOf(Role.class) : EnumSet.noneOf(Role.class);
    }
    var roles = EnumSet.noneOf(Role.class);
    names.forEach(name -> roles.add(Role.valueOf(name.toString())));
    return roles;
  }

  private static boolean isMultipart(Map<String, Object> operation) {
    if (!(operation.get("requestBody") instanceof Map<?, ?> body)) {
      return false;
    }
    return body.get("content") instanceof Map<?, ?> content
        && content.containsKey(MediaType.MULTIPART_FORM_DATA_VALUE);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> asMap(Object value) {
    return (Map<String, Object>) value;
  }

  /**
   * Una operación del contrato.
   *
   * @param roles los que pueden hacerla sobre cualquier registro
   * @param ownRoles los que solo pueden sobre lo suyo (fuera de este test)
   */
  private record Operation(
      String method,
      String path,
      Set<Role> roles,
      Set<Role> ownRoles,
      boolean hasBody,
      boolean multipart) {

    String name() {
      return method + " " + path;
    }

    /** La ruta con ids que no existen: así nada se toca y los roles con permiso reciben 404. */
    String concretePath() {
      return path.replace("{slug}", "no-existe").replaceAll("\\{[^}]+}", "999999");
    }
  }

  /** Lo que cambia en una operación con un caso aparte. */
  private record Special(String query, int withoutSession) {}
}
