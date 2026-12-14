package com.loschicharros.api.trainings.dto;

/**
 * Un jugador al pasar lista (contrato OpenAPI, {@code AttendanceEntryRequest}; H49). Las reglas
 * (obligatorios, motivo solo si faltó, 100 caracteres) las comprueba el servicio, que dice en qué
 * posición de la lista está el error.
 *
 * @param personId jugador de la plantilla del equipo
 * @param present si vino
 * @param absenceReason motivo opcional si no vino, sin datos médicos (RNF-49)
 */
public record AttendanceEntryRequest(Long personId, Boolean present, String absenceReason) {}
