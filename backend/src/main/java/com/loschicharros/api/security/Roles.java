package com.loschicharros.api.security;

/**
 * Nombres de rol y expresiones para {@code @PreAuthorize}, una por área de la matriz de permisos
 * (H28). Coinciden con los {@code x-roles} del contrato, que comprueba {@code ContractRolesIT}. Los
 * roles de una cuenta están en {@link com.loschicharros.api.users.Role}.
 */
public final class Roles {

  /** Nombre del rol en la claim {@code roles} del token y en {@code hasRole(...)}. */
  public static final String ADMIN = "ADMIN";

  /** Cualquier cuenta con sesión, tenga el rol que tenga (H29, «Mi cuenta»). */
  public static final String AUTHENTICATED = "isAuthenticated()";

  /** Rol de comunicación (noticias, H28). */
  public static final String COMMUNICATIONS = "COMMUNICATIONS";

  /** Rol del tutor: lo dan las tutelas (H31). */
  public static final String GUARDIAN = "GUARDIAN";

  /** Mis menores: solo quien es tutor; el servicio comprueba además la tutela (H32). */
  public static final String GUARDIANS = "hasRole('" + GUARDIAN + "')";

  /** Rol del coordinador deportivo (personas, equipos y competición, H28). */
  public static final String COORDINATOR = "COORDINATOR";

  /**
   * Expresión para {@code @PreAuthorize} de las acciones solo del administrador: temporadas,
   * categorías, instalaciones, clasificación a mano y usuarios.
   */
  public static final String ONLY_ADMIN = "hasRole('" + ADMIN + "')";

  /** Noticias y sus imágenes: comunicación y administrador (matriz de permisos, H28). */
  public static final String NEWS_EDITORS = "hasAnyRole('" + COMMUNICATIONS + "', '" + ADMIN + "')";

  /**
   * Personas, equipos, plantillas, competiciones, jornadas y partidos: coordinador y administrador
   * (matriz de permisos, H28).
   */
  public static final String SPORTS_MANAGERS = "hasAnyRole('" + COORDINATOR + "', '" + ADMIN + "')";

  /**
   * La foto de una persona y el escudo de un equipo: coordinador, comunicación y administrador (el
   * entrenador, en {@link #IMAGE_EDITORS_AND_COACHES}).
   */
  public static final String IMAGE_EDITORS =
      "hasAnyRole('" + COORDINATOR + "', '" + COMMUNICATIONS + "', '" + ADMIN + "')";

  /**
   * Rol del entrenador: lo suyo son los equipos donde tiene una pertenencia {@code COACH} (H33).
   */
  public static final String COACH = "COACH";

  /**
   * Plantilla con datos privados y dorsal o posición: coordinador, administrador y el entrenador de
   * ese equipo; lo comprueba {@code teams.Coaching} (H33).
   */
  public static final String SPORTS_MANAGERS_AND_COACHES =
      "hasAnyRole('" + COORDINATOR + "', '" + ADMIN + "', '" + COACH + "')";

  /**
   * La foto de una persona y el escudo de un equipo, también del entrenador sobre sus equipos y sus
   * jugadores; lo comprueba {@code teams.Coaching} (H33).
   */
  public static final String IMAGE_EDITORS_AND_COACHES =
      "hasAnyRole('"
          + COORDINATOR
          + "', '"
          + COMMUNICATIONS
          + "', '"
          + ADMIN
          + "', '"
          + COACH
          + "')";

  private Roles() {}

  /** Rol de tesorería: solo avisos a una persona (H34). */
  public static final String TREASURER = "TREASURER";

  /**
   * Publicar, listar y borrar avisos: el entrenador, la coordinación, comunicación, tesorería y la
   * administración; a qué destinatario y qué avisos lo decide {@code AnnouncementService} (H34).
   */
  public static final String ANNOUNCERS =
      "hasAnyRole('"
          + COACH
          + "', '"
          + COORDINATOR
          + "', '"
          + COMMUNICATIONS
          + "', '"
          + TREASURER
          + "', '"
          + ADMIN
          + "')";

  /**
   * Buscar a quién mandar un aviso personal: quien puede avisar a una persona (el entrenador, solo
   * las de sus equipos) (H34).
   */
  public static final String PERSON_ANNOUNCERS =
      "hasAnyRole('" + COORDINATOR + "', '" + TREASURER + "', '" + ADMIN + "', '" + COACH + "')";
}
