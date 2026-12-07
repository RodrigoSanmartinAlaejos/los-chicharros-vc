package com.loschicharros.api.users;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Token de un solo uso de una cuenta: la invitación (H22) o la recuperación de la contraseña (H24).
 * Solo se guarda su hash SHA-256; el token en claro viaja en el enlace del email (RNF-37). Sin
 * columnas de auditoría: tiene sus propias fechas, como los refresh tokens.
 */
@Entity
@Table(name = "account_tokens")
public class AccountToken {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  private User user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30, updatable = false)
  private AccountTokenType type;

  @Column(name = "token_hash", nullable = false, length = 64, updatable = false)
  private String tokenHash;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Column(name = "used_at")
  private Instant usedAt;

  protected AccountToken() {}

  AccountToken(
      User user, AccountTokenType type, String tokenHash, Instant createdAt, Instant expiresAt) {
    this.user = user;
    this.type = type;
    this.tokenHash = tokenHash;
    this.createdAt = createdAt;
    this.expiresAt = expiresAt;
  }

  /** Si todavía sirve: sin usar ni anular y sin caducar. */
  public boolean isUsable(Instant now) {
    return usedAt == null && now.isBefore(expiresAt);
  }

  /** Lo marca como usado: ya no sirve. */
  public void markUsed(Instant now) {
    this.usedAt = now;
  }

  public User getUser() {
    return user;
  }

  public AccountTokenType getType() {
    return type;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }
}
