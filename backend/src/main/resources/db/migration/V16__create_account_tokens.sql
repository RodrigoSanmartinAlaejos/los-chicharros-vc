-- Tokens de cuenta (diccionario de datos de la fase 2): la invitación (H22) y, en H24, la
-- recuperación de la contraseña. Sin columnas de auditoría: tiene sus propias fechas, como
-- refresh_tokens. Solo se guarda el SHA-256 del token: el token en claro viaja en el enlace del email
-- (RNF-37). Un token con used_at ya no sirve: se usó o se anuló al emitir otro.
CREATE TABLE account_tokens (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  type VARCHAR(30) NOT NULL,
  token_hash CHAR(64) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  used_at DATETIME(6) NULL,
  CONSTRAINT uk_account_tokens_token_hash UNIQUE (token_hash),
  CONSTRAINT ck_account_tokens_type CHECK (type IN ('INVITATION', 'PASSWORD_RESET')),
  KEY idx_account_tokens_user_type (user_id, type),
  CONSTRAINT fk_account_tokens_users FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
