package com.loschicharros.api.trainings.dto;

import java.util.List;

/**
 * La lista de un entrenamiento (contrato OpenAPI, {@code AttendanceSheet}; H49).
 *
 * @param entries los jugadores de la plantilla, por dorsal
 */
public record AttendanceSheet(TrainingSessionResponse session, List<AttendanceEntry> entries) {}
