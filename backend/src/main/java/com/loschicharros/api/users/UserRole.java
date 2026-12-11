package com.loschicharros.api.users;

import com.loschicharros.api.common.audit.CreationAuditable;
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

/** Un rol de una cuenta. No se modifica: se crea o se borra desde {@link User}. */
@Entity
@Table(name = "user_roles")
public class UserRole extends CreationAuditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  private User user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30, updatable = false)
  private Role role;

  protected UserRole() {}

  UserRole(User user, Role role) {
    this.user = user;
    this.role = role;
  }

  public Role getRole() {
    return role;
  }
}
