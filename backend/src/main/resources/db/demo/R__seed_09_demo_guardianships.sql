-- Tutelas de demo (H31, #195), solo para dev y staging, como los usuarios de demo (T18): el tutor de
-- demo, Eduardo García Linares, es el padre de dos menores de la semilla que juegan en equipos
-- distintos (infantil y juvenil), y su cuenta tiene el rol GUARDIAN, que siempre sale de las tutelas.
-- Los datos de ejemplo no se regeneran (decisión del 2026-12-01), así que las tutelas solo están
-- aquí. Repetible e idempotente: INSERT IGNORE sobre (tutor, menor) y sobre (cuenta, rol).

INSERT IGNORE INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)
SELECT g.id, m.id, 'FATHER', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM people g
  JOIN people m ON m.deleted_at IS NULL
    AND ((m.first_name = 'Nerea' AND m.last_name = 'García Delgado')
      OR (m.first_name = 'Atteneri' AND m.last_name = 'García Díaz'))
  WHERE g.first_name = 'Eduardo' AND g.last_name = 'García Linares' AND g.deleted_at IS NULL;

INSERT IGNORE INTO user_roles (user_id, role, created_at)
SELECT u.id, 'GUARDIAN', UTC_TIMESTAMP(6)
  FROM users u
  WHERE u.email = 'tutor@demo.loschicharros.test'
    AND EXISTS (SELECT 1 FROM guardianships g WHERE g.guardian_id = u.person_id);
