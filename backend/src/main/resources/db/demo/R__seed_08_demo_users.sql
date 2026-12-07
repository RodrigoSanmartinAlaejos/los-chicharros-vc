-- Usuarios de demo de cada rol (T18, #216), solo para dev y staging: esta carpeta no está en
-- db/seed, así que nunca llega a prod, ni en la carga única de los datos de ejemplo (regla 4 de bases
-- de datos). El nombre empieza por seed_08 para que Flyway la aplique después de las personas.
--
-- Las cuentas se crean sin contraseña: al arrancar en dev o staging, DemoPasswords les pone la de
-- DEMO_PASSWORD, que no está en el repositorio. El dominio .test está reservado y no tiene buzones.
-- Cada cuenta va enlazada a una persona adulta de la semilla, buscada por nombre y apellidos.
-- Repetible e idempotente: INSERT IGNORE sobre el email y sobre (cuenta, rol).

-- Socio
INSERT IGNORE INTO users (person_id, email, password_hash, active, created_at, updated_at)
SELECT p.id, 'socio@demo.loschicharros.test', NULL, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people p
  WHERE p.first_name = 'Lucas' AND p.last_name = 'Díaz Alonso' AND p.deleted_at IS NULL
  LIMIT 1;
INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'MEMBER', UTC_TIMESTAMP(6) FROM users u WHERE u.email = 'socio@demo.loschicharros.test';

-- Tutor: sus dos menores y el rol GUARDIAN llegan con las tutelas (H31)
INSERT IGNORE INTO users (person_id, email, password_hash, active, created_at, updated_at)
SELECT p.id, 'tutor@demo.loschicharros.test', NULL, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people p
  WHERE p.first_name = 'Eduardo' AND p.last_name = 'García Linares' AND p.deleted_at IS NULL
  LIMIT 1;
INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'MEMBER', UTC_TIMESTAMP(6) FROM users u WHERE u.email = 'tutor@demo.loschicharros.test';

-- Entrenador del juvenil masculino en la semilla de equipos
INSERT IGNORE INTO users (person_id, email, password_hash, active, created_at, updated_at)
SELECT p.id, 'entrenador@demo.loschicharros.test', NULL, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people p
  WHERE p.first_name = 'Raúl' AND p.last_name = 'Cabrera Reyes' AND p.deleted_at IS NULL
  LIMIT 1;
INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'COACH', UTC_TIMESTAMP(6) FROM users u WHERE u.email = 'entrenador@demo.loschicharros.test';

-- Coordinación
INSERT IGNORE INTO users (person_id, email, password_hash, active, created_at, updated_at)
SELECT p.id, 'coordinacion@demo.loschicharros.test', NULL, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people p
  WHERE p.first_name = 'Zaida' AND p.last_name = 'Díaz Herrera' AND p.deleted_at IS NULL
  LIMIT 1;
INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'COORDINATOR', UTC_TIMESTAMP(6) FROM users u WHERE u.email = 'coordinacion@demo.loschicharros.test';

-- Comunicación
INSERT IGNORE INTO users (person_id, email, password_hash, active, created_at, updated_at)
SELECT p.id, 'comunicacion@demo.loschicharros.test', NULL, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people p
  WHERE p.first_name = 'Tania' AND p.last_name = 'González Expósito' AND p.deleted_at IS NULL
  LIMIT 1;
INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'COMMUNICATIONS', UTC_TIMESTAMP(6) FROM users u WHERE u.email = 'comunicacion@demo.loschicharros.test';

-- Tesorería
INSERT IGNORE INTO users (person_id, email, password_hash, active, created_at, updated_at)
SELECT p.id, 'tesoreria@demo.loschicharros.test', NULL, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people p
  WHERE p.first_name = 'Manuel' AND p.last_name = 'Rodríguez Díaz' AND p.deleted_at IS NULL
  LIMIT 1;
INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'TREASURER', UTC_TIMESTAMP(6) FROM users u WHERE u.email = 'tesoreria@demo.loschicharros.test';

-- Administración
INSERT IGNORE INTO users (person_id, email, password_hash, active, created_at, updated_at)
SELECT p.id, 'admin@demo.loschicharros.test', NULL, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people p
  WHERE p.first_name = 'Nayra' AND p.last_name = 'González Toledo' AND p.deleted_at IS NULL
  LIMIT 1;
INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'ADMIN', UTC_TIMESTAMP(6) FROM users u WHERE u.email = 'admin@demo.loschicharros.test';
