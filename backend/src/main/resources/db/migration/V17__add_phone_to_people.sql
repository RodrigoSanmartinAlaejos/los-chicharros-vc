-- Teléfono de contacto de cada persona (diccionario de datos de la fase 2, H29). Opcional; la API
-- valida el formato. Nunca sale en las respuestas públicas (RNF-17).
ALTER TABLE people ADD COLUMN phone VARCHAR(20) NULL AFTER birth_date;
