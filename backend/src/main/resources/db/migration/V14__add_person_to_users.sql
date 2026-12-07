-- Cada cuenta es de una persona del club (diccionario de datos de la fase 2, ADR-003). person_id
-- solo es nula en el administrador inicial. password_hash es nula mientras la invitación está
-- pendiente (H22): esa cuenta no puede iniciar sesión. Una sentencia por cambio, como pide TiDB
-- para no mezclar claves ajenas con otros cambios (ADR-005).
ALTER TABLE users ADD COLUMN person_id BIGINT UNSIGNED NULL AFTER id;

ALTER TABLE users ADD CONSTRAINT uk_users_person UNIQUE (person_id);

ALTER TABLE users ADD CONSTRAINT fk_users_people FOREIGN KEY (person_id) REFERENCES people (id)
  ON DELETE RESTRICT;

ALTER TABLE users MODIFY COLUMN password_hash VARCHAR(100) NULL;
