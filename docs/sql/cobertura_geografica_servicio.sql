-- MySQL 8.0.16+. Ejecutar despues de ubicacion_cobertura_trabajador.sql y sin --force.
SET @ddl_servicio = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'servicios' AND COLUMN_NAME = 'latitud_cobertura'),
    'SELECT 1', 'ALTER TABLE servicios ADD COLUMN latitud_cobertura DECIMAL(9,6) NULL');
PREPARE ddl_servicio FROM @ddl_servicio;
EXECUTE ddl_servicio;
DEALLOCATE PREPARE ddl_servicio;

SET @ddl_servicio = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'servicios' AND COLUMN_NAME = 'longitud_cobertura'),
    'SELECT 1', 'ALTER TABLE servicios ADD COLUMN longitud_cobertura DECIMAL(9,6) NULL');
PREPARE ddl_servicio FROM @ddl_servicio;
EXECUTE ddl_servicio;
DEALLOCATE PREPARE ddl_servicio;

SET @ddl_servicio = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'servicios' AND COLUMN_NAME = 'radio_cobertura_km'),
    'SELECT 1', 'ALTER TABLE servicios ADD COLUMN radio_cobertura_km INT NULL');
PREPARE ddl_servicio FROM @ddl_servicio;
EXECUTE ddl_servicio;
DEALLOCATE PREPARE ddl_servicio;

SET @ddl_servicio = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'servicios' AND COLUMN_NAME = 'localidad_cobertura'),
    'SELECT 1', 'ALTER TABLE servicios ADD COLUMN localidad_cobertura VARCHAR(180) NULL');
PREPARE ddl_servicio FROM @ddl_servicio;
EXECUTE ddl_servicio;
DEALLOCATE PREPARE ddl_servicio;

SET @cobertura_migrada = EXISTS(SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'servicios'
      AND CONSTRAINT_NAME = 'ck_servicio_cobertura_geografica');

-- Copiar una sola vez a los servicios existentes que carezcan de cobertura individual.
-- La restriccion instalada al final evita que una reejecucion reponga coberturas eliminadas.
UPDATE servicios s
JOIN perfiles_trabajador p ON p.id = s.perfil_trabajador_id
SET s.latitud_cobertura = p.latitud_base,
    s.longitud_cobertura = p.longitud_base,
    s.radio_cobertura_km = p.radio_cobertura_km
WHERE NOT @cobertura_migrada AND s.eliminado = FALSE
  AND s.latitud_cobertura IS NULL AND s.longitud_cobertura IS NULL
  AND s.radio_cobertura_km IS NULL AND s.localidad_cobertura IS NULL
  AND p.latitud_base BETWEEN -90 AND 90 AND p.longitud_base BETWEEN -180 AND 180
  AND p.radio_cobertura_km BETWEEN 5 AND 50;

SET @ddl_servicio = IF(@cobertura_migrada, 'SELECT 1',
    'ALTER TABLE servicios ADD CONSTRAINT ck_servicio_cobertura_geografica CHECK (
      (latitud_cobertura IS NULL AND longitud_cobertura IS NULL AND radio_cobertura_km IS NULL
       AND localidad_cobertura IS NULL)
      OR (latitud_cobertura IS NOT NULL AND longitud_cobertura IS NOT NULL AND radio_cobertura_km IS NOT NULL
        AND latitud_cobertura BETWEEN -90 AND 90 AND longitud_cobertura BETWEEN -180 AND 180
        AND radio_cobertura_km BETWEEN 5 AND 50))');
PREPARE ddl_servicio FROM @ddl_servicio;
EXECUTE ddl_servicio;
DEALLOCATE PREPARE ddl_servicio;
