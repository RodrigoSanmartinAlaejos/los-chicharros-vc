package com.loschicharros.api.me.dto;

import com.loschicharros.api.people.Person;
import com.loschicharros.api.people.Relationship;
import java.time.LocalDate;
import java.util.List;

/**
 * Un menor a mi cargo (contrato OpenAPI, {@code Dependant}; H32): sus datos privados, que solo ven
 * sus tutores, la coordinación y la administración, qué soy de él y sus equipos de la temporada.
 */
public record Dependant(
    Long id,
    String firstName,
    String lastName,
    LocalDate birthDate,
    String phone,
    String photoUrl,
    boolean imageConsent,
    Relationship relationship,
    List<DependantTeam> teams) {

  public static Dependant from(Person minor, Relationship relationship, List<DependantTeam> teams) {
    return new Dependant(
        minor.getId(),
        minor.getFirstName(),
        minor.getLastName(),
        minor.getBirthDate(),
        minor.getPhone(),
        minor.getPhotoUrl(),
        minor.hasImageConsent(),
        relationship,
        teams);
  }
}
