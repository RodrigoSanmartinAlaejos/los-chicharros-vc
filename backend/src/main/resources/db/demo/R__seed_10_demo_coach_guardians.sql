-- Tutores de demo para la plantilla del entrenador (H33, #197), solo para dev y staging: el
-- entrenador de demo (Raúl Cabrera Reyes, `entrenador@demo`) entrena el juvenil masculino, donde
-- todos son menores sin tutores registrados. Tres madres y padres ficticios, sin cuenta y con
-- teléfonos inventados, para que la plantilla privada enseñe a quién llamar. Los datos de ejemplo
-- no se regeneran (decisión del 2026-12-01). Repetible e idempotente.

INSERT INTO people (first_name, last_name, birth_date, phone, image_consent, created_at, updated_at)
SELECT 'Mónica', 'Perera Díaz', '1979-05-12', '600 111 201', FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM people WHERE first_name = 'Mónica' AND last_name = 'Perera Díaz');
INSERT INTO people (first_name, last_name, birth_date, phone, image_consent, created_at, updated_at)
SELECT 'Juan', 'Linares Pérez', '1976-10-03', '600 111 202', FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM people WHERE first_name = 'Juan' AND last_name = 'Linares Pérez');
INSERT INTO people (first_name, last_name, birth_date, phone, image_consent, created_at, updated_at)
SELECT 'Carmen', 'Afonso Luis', '1981-02-27', '600 111 203', FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM people WHERE first_name = 'Carmen' AND last_name = 'Afonso Luis');

INSERT IGNORE INTO guardianships (guardian_id, minor_id, relationship, created_at, updated_at)
SELECT g.id, m.id, pair.relationship, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
  FROM (SELECT 'Mónica' AS gf, 'Perera Díaz' AS gl, 'David' AS mf, 'Morales Perera' AS ml, 'MOTHER' AS relationship
        UNION ALL SELECT 'Juan', 'Linares Pérez', 'Jonay', 'Linares Herrera', 'FATHER'
        UNION ALL SELECT 'Carmen', 'Afonso Luis', 'David', 'Herrera Afonso', 'MOTHER') pair
  JOIN people g ON g.first_name = pair.gf AND g.last_name = pair.gl AND g.deleted_at IS NULL
  JOIN people m ON m.first_name = pair.mf AND m.last_name = pair.ml AND m.deleted_at IS NULL;
