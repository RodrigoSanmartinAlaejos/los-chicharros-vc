package com.loschicharros.api.users;

import com.loschicharros.api.common.audit.Auditable;
import com.loschicharros.api.people.Person;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

/**
 * Cuenta con la que se inicia sesión. Es de una persona del club (salvo el administrador inicial,
 * ADR-003) y tiene uno o varios roles. Sin contraseña, la invitación está pendiente (H22) y no
 * puede entrar.
 */
@Entity
@Table(name = "users")
public class User extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "person_id")
  private Person person;

  @Column(nullable = false, length = 254)
  private String email;

  @Column(name = "password_hash", length = 100)
  private String passwordHash;

  @Column(nullable = false)
  private boolean active = true;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  // Los roles de una página de cuentas se cargan en una sola consulta, no una por cuenta
  @BatchSize(size = 100)
  @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<UserRole> roles = new ArrayList<>();

  protected User() {}

  /** Cuenta nueva y activa; el email se guarda en minúsculas. */
  public User(String email, String passwordHash) {
    this.email = normalizeEmail(email);
    this.passwordHash = passwordHash;
  }

  /**
   * Cuenta nueva de una persona del club, sin contraseña: la invitación queda pendiente hasta que
   * la crea desde el enlace del email (H22, H23).
   */
  public static User invite(Person person, String email) {
    var user = new User(email, null);
    user.person = person;
    return user;
  }

  /** Forma en que se guardan y se buscan los emails: sin espacios alrededor y en minúsculas. */
  public static String normalizeEmail(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }

  /** Si puede iniciar sesión: activa, no borrada y con contraseña (invitación aceptada). */
  public boolean canLogIn() {
    return active && deletedAt == null && passwordHash != null;
  }

  /** Si todavía no ha creado su contraseña. */
  public boolean isInvitationPending() {
    return passwordHash == null;
  }

  /** Cambia la contraseña por la de ese hash BCrypt (usuarios de demo y, en H23, la invitación). */
  public void changePassword(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  /** Cambia el email, que se guarda normalizado (H26). */
  public void changeEmail(String email) {
    this.email = normalizeEmail(email);
  }

  /** Activa o desactiva la cuenta. Desactivada, no puede entrar ni renovar la sesión (H26). */
  public void setActive(boolean active) {
    this.active = active;
  }

  /** Deja exactamente esos roles: quita los que sobran y añade los que faltan (H26). */
  public void replaceRoles(Set<Role> newRoles) {
    roles.removeIf(userRole -> !newRoles.contains(userRole.getRole()));
    newRoles.forEach(this::addRole);
  }

  /** Añade el rol si aún no lo tiene. */
  public void addRole(Role role) {
    if (!getRoles().contains(role)) {
      roles.add(new UserRole(this, role));
    }
  }

  /** Quita el rol si lo tiene. */
  public void removeRole(Role role) {
    roles.removeIf(userRole -> userRole.getRole() == role);
  }

  /** Roles de la cuenta, en el orden del enum. */
  public Set<Role> getRoles() {
    var result = EnumSet.noneOf(Role.class);
    roles.forEach(userRole -> result.add(userRole.getRole()));
    return result;
  }

  public Long getId() {
    return id;
  }

  public Person getPerson() {
    return person;
  }

  public String getEmail() {
    return email;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public boolean isActive() {
    return active;
  }

  public boolean isDeleted() {
    return deletedAt != null;
  }
}
