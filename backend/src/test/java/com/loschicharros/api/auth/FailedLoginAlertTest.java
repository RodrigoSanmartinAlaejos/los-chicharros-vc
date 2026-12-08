package com.loschicharros.api.auth;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.loschicharros.api.common.web.WebProperties;
import com.loschicharros.api.mail.MailService;
import com.loschicharros.api.users.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** El aviso de intentos fallidos sale como mucho una vez cada 15 minutos por cuenta (RNF-42). */
class FailedLoginAlertTest {

  private final MailService mail = mock(MailService.class);
  private final MutableClock clock = new MutableClock();
  private final FailedLoginAlert alert =
      new FailedLoginAlert(
          mail,
          new WebProperties("http://localhost:4200"),
          new LoginProtectionProperties(null, null, null),
          clock);

  @Test
  void shouldAlertOncePerAccountEveryFifteenMinutes() {
    var marta = user(1L, "marta@correo.example");
    var javi = user(2L, "javi@correo.example");

    alert.send(marta);
    alert.send(marta);
    alert.send(javi);
    verify(mail, times(1))
        .send(
            eq("marta@correo.example"),
            eq(FailedLoginAlert.SUBJECT),
            eq(FailedLoginAlert.TEMPLATE),
            anyMap());
    verify(mail, times(1))
        .send(
            eq("javi@correo.example"),
            eq(FailedLoginAlert.SUBJECT),
            eq(FailedLoginAlert.TEMPLATE),
            anyMap());

    clock.advance(Duration.ofMinutes(14));
    alert.send(marta);
    verify(mail, times(1))
        .send(
            eq("marta@correo.example"),
            eq(FailedLoginAlert.SUBJECT),
            eq(FailedLoginAlert.TEMPLATE),
            anyMap());

    clock.advance(Duration.ofMinutes(1));
    alert.send(marta);
    verify(mail, times(2))
        .send(
            eq("marta@correo.example"),
            eq(FailedLoginAlert.SUBJECT),
            eq(FailedLoginAlert.TEMPLATE),
            anyMap());
    verify(mail, never())
        .send(
            eq("nadie@correo.example"),
            eq(FailedLoginAlert.SUBJECT),
            eq(FailedLoginAlert.TEMPLATE),
            anyMap());
  }

  private static User user(Long id, String email) {
    var user = mock(User.class);
    when(user.getId()).thenReturn(id);
    when(user.getEmail()).thenReturn(email);
    return user;
  }

  /** Reloj que solo avanza cuando el test lo pide. */
  private static final class MutableClock extends Clock {
    private Instant now = Instant.parse("2026-12-08T18:00:00Z");

    void advance(Duration duration) {
      now = now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }
}
