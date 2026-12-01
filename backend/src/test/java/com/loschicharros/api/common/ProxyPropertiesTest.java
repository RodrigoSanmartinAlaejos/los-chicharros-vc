package com.loschicharros.api.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.loschicharros.api.common.web.ProxyProperties;
import org.junit.jupiter.api.Test;

/** Validación de {@code PROXY_SECRET} al arrancar (#94). */
class ProxyPropertiesTest {

  @Test
  void shouldBeDisabledWithoutSecret() {
    assertThat(new ProxyProperties(null).enabled()).isFalse();
    assertThat(new ProxyProperties("  ").enabled()).isFalse();
  }

  @Test
  void shouldRejectAShortSecret() {
    assertThatThrownBy(() -> new ProxyProperties("corto"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("PROXY_SECRET debe tener al menos 32 caracteres");
  }

  @Test
  void shouldAcceptALongSecret() {
    assertThat(new ProxyProperties("x".repeat(32)).enabled()).isTrue();
  }
}
