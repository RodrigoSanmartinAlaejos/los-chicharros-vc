package com.loschicharros.api.people;

import com.loschicharros.api.common.audit.Auditable;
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

/**
 * Tutela (H31): un adulto es madre, padre o tutor legal de un menor. No se modifica: se crea o se
 * borra. Si una de las dos personas se borra (borrado lógico), la fila se queda para el historial y
 * las consultas no la ven.
 */
@Entity
@Table(name = "guardianships")
public class Guardianship extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "guardian_id", nullable = false, updatable = false)
  private Person guardian;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "minor_id", nullable = false, updatable = false)
  private Person minor;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30, updatable = false)
  private Relationship relationship;

  protected Guardianship() {}

  Guardianship(Person guardian, Person minor, Relationship relationship) {
    this.guardian = guardian;
    this.minor = minor;
    this.relationship = relationship;
  }

  public Long getId() {
    return id;
  }

  public Person getGuardian() {
    return guardian;
  }

  public Person getMinor() {
    return minor;
  }

  public Relationship getRelationship() {
    return relationship;
  }
}
