package com.loschicharros.api.trainings.dto;

import java.util.List;

/**
 * Estadísticas de asistencia de un equipo (contrato OpenAPI, {@code TeamStats}; H50).
 *
 * @param sessions entrenamientos no cancelados con lista pasada
 * @param attendance la del equipo: todas las filas de esas listas
 * @param players la plantilla actual, por dorsal
 */
public record TeamStats(
    Long teamId, long sessions, AttendanceRate attendance, List<PlayerStats> players) {}
