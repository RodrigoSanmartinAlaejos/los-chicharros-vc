package com.loschicharros.api.people;

import com.loschicharros.api.common.audit.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Jugador o entrenador del club. El borrado es lógico: una persona borrada tiene {@code deletedAt},
 * el panel ya no la encuentra ({@code PersonRepository} la filtra), pero su fila sigue ahí para las
 * plantillas y los resultados de temporadas pasadas. No se usa {@code @SQLRestriction}: también la
 * quitaría de esas plantillas al cargarlas con su equipo.
 */
@Entity
@Table(name = "people")
public class Person extends Auditable {

  /** Edad desde la que una persona es adulta: puede tener cuenta (RNF-19) y ser tutora (H31). */
  public static final int ADULT_AGE = 18;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "first_name", nullable = false, length = 60)
  private String firstName;

  @Column(name = "last_name", nullable = false, length = 100)
  private String lastName;

  @Column(name = "birth_date")
  private LocalDate birthDate;

  @Column(length = 20)
  private String phone;

  @Column(name = "photo_url", length = 500)
  private String photoUrl;

  @Column(name = "image_consent", nullable = false)
  private boolean imageConsent;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  protected Person() {}

  public Person(String firstName, String lastName, LocalDate birthDate, boolean imageConsent) {
    update(firstName, lastName, birthDate, null, imageConsent);
  }

  /**
   * Cambia los datos editables desde el panel (la foto se sube aparte, en H14). El teléfono vacío
   * se guarda como {@code null}.
   */
  public void update(
      String firstName, String lastName, LocalDate birthDate, String phone, boolean imageConsent) {
    this.firstName = firstName;
    this.lastName = lastName;
    this.birthDate = birthDate;
    changeContact(phone, imageConsent);
  }

  /** Lo que cada uno cambia desde su perfil (H29): el teléfono y el consentimiento de imagen. */
  public void changeContact(String phone, boolean imageConsent) {
    this.phone = phone == null || phone.isBlank() ? null : phone.strip();
    this.imageConsent = imageConsent;
  }

  /** La foto, ya guardada (H14). La web pública solo la muestra con consentimiento de imagen. */
  public void changePhoto(String photoUrl) {
    this.photoUrl = photoUrl;
  }

  /** Nombre que queda al anonimizar a una persona (H37). */
  public static final String DELETED_NAME = "Persona eliminada";

  /**
   * Anonimiza a la persona al atender una petición de borrado de sus datos (H37, RNF-20): nombre
   * «Persona eliminada», sin apellidos, fecha de nacimiento, teléfono, foto ni consentimiento de
   * imagen. La fila se queda, para que sus partidos y plantillas pasadas sigan intactos.
   */
  public void anonymize() {
    this.firstName = DELETED_NAME;
    this.lastName = "";
    this.birthDate = null;
    this.phone = null;
    this.photoUrl = null;
    this.imageConsent = false;
  }

  /** Borrado lógico: desde ahora la persona no aparece en ninguna consulta. */
  public void markDeleted(Instant when) {
    this.deletedAt = when;
  }

  public Long getId() {
    return id;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public LocalDate getBirthDate() {
    return birthDate;
  }

  /** Teléfono de contacto; nunca sale en las respuestas públicas (RNF-17). */
  public String getPhone() {
    return phone;
  }

  public String getPhotoUrl() {
    return photoUrl;
  }

  public boolean hasImageConsent() {
    return imageConsent;
  }

  /**
   * Si ese día ya ha cumplido {@link #ADULT_AGE} años. Sin fecha de nacimiento no se sabe: {@code
   * null}.
   */
  public Boolean isAdultOn(LocalDate day) {
    return birthDate == null ? null : !birthDate.plusYears(ADULT_AGE).isAfter(day);
  }

  public boolean isDeleted() {
    return deletedAt != null;
  }
}
