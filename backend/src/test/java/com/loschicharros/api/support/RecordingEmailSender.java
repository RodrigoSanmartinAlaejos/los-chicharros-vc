package com.loschicharros.api.support;

import com.loschicharros.api.mail.EmailMessage;
import com.loschicharros.api.mail.EmailSender;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestComponent;

/**
 * {@link EmailSender} de los tests: guarda los emails en memoria para que el test los compruebe.
 * Con {@link #failWith} falla como lo haría Brevo o Mailpit caídos (RNF-41).
 */
@TestComponent
public class RecordingEmailSender implements EmailSender {

  private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();
  private volatile RuntimeException failure;

  @Override
  public void send(EmailMessage message) {
    if (failure != null) {
      throw failure;
    }
    sent.add(message);
  }

  /** Los envíos siguientes lanzan {@code failure} hasta el próximo {@link #clear()}. */
  public void failWith(RuntimeException failure) {
    this.failure = failure;
  }

  public List<EmailMessage> sent() {
    return List.copyOf(sent);
  }

  public void clear() {
    sent.clear();
    failure = null;
  }
}
