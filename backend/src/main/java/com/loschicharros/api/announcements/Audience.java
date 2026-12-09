package com.loschicharros.api.announcements;

/** A quién va un aviso (contrato OpenAPI, {@code Audience}). */
public enum Audience {
  /** Todo el club. */
  CLUB,
  /** Un equipo: sus jugadores, sus entrenadores y los tutores de sus menores. */
  TEAM,
  /** Una persona; si es menor, sus tutores. */
  PERSON
}
