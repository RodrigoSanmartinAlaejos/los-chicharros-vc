package com.loschicharros.api.audit;

/** Qué se hizo en un cambio del historial ({@code ck_audit_log_action}). */
public enum AuditAction {
  /** Primer resultado de un partido (H38, H42). */
  RESULT_ENTERED,
  /** Resultado cambiado o quitado (H40, y al aplazar, cancelar o reprogramar un finalizado). */
  RESULT_CORRECTED,
  /** Incomparecencia registrada (H41). */
  FORFEIT_RECORDED
}
