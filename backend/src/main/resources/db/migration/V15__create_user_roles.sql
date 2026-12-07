-- Roles de cada cuenta (diccionario de datos de la fase 2). Una fila no se modifica: se crea o se
-- borra, así que solo lleva created_at y created_by. Las cuentas que ya existen son las del
-- administrador de la fase 1 y reciben el rol ADMIN.
CREATE TABLE user_roles (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  role VARCHAR(30) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  created_by BIGINT UNSIGNED NULL,
  CONSTRAINT uk_user_roles_user_role UNIQUE (user_id, role),
  CONSTRAINT ck_user_roles_role CHECK (role IN ('MEMBER', 'GUARDIAN', 'COACH', 'COORDINATOR',
    'COMMUNICATIONS', 'TREASURER', 'ADMIN')),
  KEY idx_user_roles_created_by (created_by),
  CONSTRAINT fk_user_roles_users FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_roles_created_by FOREIGN KEY (created_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

INSERT INTO user_roles (user_id, role, created_at)
SELECT id, 'ADMIN', UTC_TIMESTAMP(6) FROM users;
