package com.loschicharros.api.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loschicharros.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * IP real que manda el SSR en Render (#94): con el secreto compartido, {@code X-Client-IP} cuenta
 * como la IP del visitante; sin él, todos los que llegan por el mismo proxy comparten límite.
 */
@TestPropertySource(properties = "app.proxy.secret=" + ClientIpIT.SECRET)
class ClientIpIT extends AbstractIntegrationTest {

  static final String SECRET = "secreto-compartido-de-prueba-con-32-caracteres";
  private static final String RENDER_PROXY = "10.0.0.1";

  @Test
  void shouldLimitEachVisitorOnItsOwnWhenTheSecretMatches() throws Exception {
    // 21 visitantes distintos detrás del mismo proxy: ninguno llega al límite de 20 por minuto
    for (var i = 1; i <= 21; i++) {
      mockMvc
          .perform(
              logout().header("X-Client-IP", "203.0.113." + i).header("X-Proxy-Secret", SECRET))
          .andExpect(status().isNoContent());
    }
  }

  @Test
  void shouldIgnoreClientIpWithAWrongSecret() throws Exception {
    for (var i = 1; i <= 20; i++) {
      mockMvc
          .perform(
              logout().header("X-Client-IP", "203.0.113." + i).header("X-Proxy-Secret", "otro"))
          .andExpect(status().isNoContent());
    }

    // Sin el secreto bueno, las 21 cuentan como la IP del proxy
    mockMvc
        .perform(logout().header("X-Client-IP", "198.51.100.1").header("X-Proxy-Secret", "otro"))
        .andExpect(status().isTooManyRequests());
  }

  @Test
  void shouldIgnoreAClientIpThatIsNotAnIp() throws Exception {
    for (var i = 1; i <= 20; i++) {
      mockMvc
          .perform(
              logout().header("X-Client-IP", "visitante-" + i).header("X-Proxy-Secret", SECRET))
          .andExpect(status().isNoContent());
    }

    mockMvc
        .perform(logout().header("X-Client-IP", "otro").header("X-Proxy-Secret", SECRET))
        .andExpect(status().isTooManyRequests());
  }

  private static MockHttpServletRequestBuilder logout() {
    return post("/api/v1/auth/logout")
        .with(request -> {
          request.setRemoteAddr(RENDER_PROXY);
          return request;
        });
  }
}
