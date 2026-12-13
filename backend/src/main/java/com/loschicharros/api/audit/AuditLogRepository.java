package com.loschicharros.api.audit;

import org.springframework.data.repository.Repository;

/**
 * Historial de cambios: solo guardar (y leer, H43). Extiende {@link Repository} y no {@code
 * JpaRepository} para que no exista ningún método de borrar (RNF-47).
 */
public interface AuditLogRepository extends Repository<AuditLog, Long> {

  AuditLog save(AuditLog entry);
}
