-- Datos de desarrollo. NO se ejecuta automaticamente al levantar la app;
-- se corre a mano, una sola vez, contra una base recien creada:
--   psql -d parla -f seed-dev.sql
-- No es idempotente: asume que las tablas estan vacias.

INSERT INTO users (email, name, description, locale) VALUES
    ('camila.rossi@example.com', 'Camila Rossi', 'Preparacion de entrevistas y presentaciones en ingles de negocios.', 'es'),
    ('diego.ferran@example.com', 'Diego Ferran', 'Clases distendidas orientadas a fluidez conversacional.', 'es'),
    ('sofia.klein@example.com', 'Sofia Klein', 'Preparacion de IELTS con simulacros corregidos y devolucion escrita.', 'es'),
    ('martin.aguirre@example.com', 'Martin Aguirre', 'Ingles desde cero, con seguimiento semanal por escrito.', 'es');

INSERT INTO tutor_profiles (tutor_id, headline, presentation, published, minutes_per_class, modality, address)
SELECT user_id, 'C2 - Business English - 6 anios', description, TRUE, 50, 'VIRTUAL', NULL
FROM users WHERE email = 'camila.rossi@example.com';

INSERT INTO tutor_profiles (tutor_id, headline, presentation, published, minutes_per_class, modality, address)
SELECT user_id, 'B2-C1 - Conversacion - 4 anios', description, TRUE, 45, 'PRESENCIAL', 'Thames 1580, CABA'
FROM users WHERE email = 'diego.ferran@example.com';

INSERT INTO tutor_profiles (tutor_id, headline, presentation, published, minutes_per_class, modality, address)
SELECT user_id, 'IELTS - Academic writing - 9 anios', description, TRUE, 60, 'VIRTUAL', NULL
FROM users WHERE email = 'sofia.klein@example.com';

INSERT INTO tutor_profiles (tutor_id, headline, presentation, published, minutes_per_class, modality, address)
SELECT user_id, 'A1-B1 - Ingles desde cero - 3 anios', description, TRUE, 50, 'VIRTUAL', NULL
FROM users WHERE email = 'martin.aguirre@example.com';

INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency)
SELECT user_id, 'en', 'B2', 'C2', 8500, 'ARS' FROM users WHERE email = 'camila.rossi@example.com';

INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency)
SELECT user_id, 'en', 'A2', 'C1', 6900, 'ARS' FROM users WHERE email = 'diego.ferran@example.com';

INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency)
SELECT user_id, 'en', 'B2', 'C2', 11200, 'ARS' FROM users WHERE email = 'sofia.klein@example.com';

INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency)
SELECT user_id, 'de', 'A1', 'B1', 9800, 'ARS' FROM users WHERE email = 'sofia.klein@example.com';

INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency)
SELECT user_id, 'en', 'A1', 'B1', 5400, 'ARS' FROM users WHERE email = 'martin.aguirre@example.com';
