package com.loschicharros.api.trainings;

/**
 * Recuento de una persona: filas y cuántas a favor (asistió o aceptó la convocatoria). Lo devuelven
 * las consultas agrupadas de {@link AttendanceRepository}.
 */
record AttendanceTally(Long personId, Long total, Long yes) {}
