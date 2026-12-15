package com.loschicharros.api.trainings.dto;

/**
 * Asistencia a los entrenamientos (contrato OpenAPI, {@code AttendanceRate}; H50, H51).
 *
 * @param counted entrenamientos no cancelados con lista pasada en los que se cuenta
 * @param attended de ellos, a los que asistió
 * @param rate de 0 a 1; {@code null} si aún no cuenta ninguno
 */
public record AttendanceRate(long counted, long attended, Double rate) {

  public static AttendanceRate of(long counted, long attended) {
    return new AttendanceRate(counted, attended, counted == 0 ? null : (double) attended / counted);
  }
}
