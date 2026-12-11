package com.loschicharros.api.users;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;

/**
 * Petición de borrado de los datos de una cuenta (H37, RNF-20): el administrador la atiende antes
 * de {@link #DEADLINE}. Atendida, la persona queda anonimizada y la cuenta desactivada.
 */
@Entity
@Table(name = "deletion_requests")
public class DeletionRequest {

  /** Plazo para atenderla (RNF-20). */
  public static final Duration DEADLINE = Duration.ofDays(30);

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  private User user;

  @Column(name = "requested_at", nullable = false, updatable = false)
  private Instant requestedAt;

  @Column(name = "due_at", nullable = false, updatable = false)
  private Instant dueAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "completed_by")
  private User completedBy;

  protected DeletionRequest() {}

  public DeletionRequest(User user, Instant requestedAt) {
    this.user = user;
    this.requestedAt = requestedAt;
    this.dueAt = requestedAt.plus(DEADLINE);
  }

  /** La marca como atendida. */
  public void complete(User admin, Instant when) {
    this.completedBy = admin;
    this.completedAt = when;
  }

  public Long getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public Instant getRequestedAt() {
    return requestedAt;
  }

  public Instant getDueAt() {
    return dueAt;
  }

  public Instant getCompletedAt() {
    return completedAt;
  }

  public boolean isCompleted() {
    return completedAt != null;
  }
}
