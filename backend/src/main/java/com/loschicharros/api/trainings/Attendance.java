package com.loschicharros.api.trainings;

import com.loschicharros.api.common.audit.Auditable;
import com.loschicharros.api.people.Person;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Si un jugador de la plantilla vino a un entrenamiento y, si faltó, el motivo opcional (H49). El
 * motivo no lleva datos médicos (RNF-49).
 */
@Entity
@Table(name = "attendances")
public class Attendance extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "session_id", nullable = false, updatable = false)
  private TrainingSession session;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "person_id", nullable = false, updatable = false)
  private Person person;

  @Column(nullable = false)
  private boolean present;

  /** Solo si faltó ({@code ck_attendances_reason}); {@code null} si no lo dijo. */
  @Column(name = "absence_reason", length = 100)
  private String absenceReason;

  protected Attendance() {}

  Attendance(TrainingSession session, Person person, boolean present, String absenceReason) {
    this.session = session;
    this.person = person;
    mark(present, absenceReason);
  }

  /** Corrige la asistencia; si vino, el motivo se borra. */
  void mark(boolean present, String absenceReason) {
    this.present = present;
    this.absenceReason = present ? null : absenceReason;
  }

  public Long getId() {
    return id;
  }

  public TrainingSession getSession() {
    return session;
  }

  public Person getPerson() {
    return person;
  }

  public boolean isPresent() {
    return present;
  }

  public String getAbsenceReason() {
    return absenceReason;
  }
}
