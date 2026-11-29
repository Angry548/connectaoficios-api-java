-- MySQL 8.0.16+. Seleccionar previamente la base de ConnectaOficios autorizada.
-- Ejecutar sin --force. Cada ALTER de MySQL confirma sus propios cambios.
SET @ddl_cobertura = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'perfiles_trabajador' AND COLUMN_NAME = 'latitud_base'),
    'DO 0', 'ALTER TABLE perfiles_trabajador ADD COLUMN latitud_base DECIMAL(9,6) NULL');
PREPARE ddl_cobertura FROM @ddl_cobertura;
EXECUTE ddl_cobertura;
DEALLOCATE PREPARE ddl_cobertura;

SET @ddl_cobertura = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'perfiles_trabajador' AND COLUMN_NAME = 'longitud_base'),
    'DO 0', 'ALTER TABLE perfiles_trabajador ADD COLUMN longitud_base DECIMAL(9,6) NULL');
PREPARE ddl_cobertura FROM @ddl_cobertura;
EXECUTE ddl_cobertura;
DEALLOCATE PREPARE ddl_cobertura;

SET @ddl_cobertura = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'perfiles_trabajador' AND COLUMN_NAME = 'radio_cobertura_km'),
    'DO 0', 'ALTER TABLE perfiles_trabajador ADD COLUMN radio_cobertura_km INT NULL');
PREPARE ddl_cobertura FROM @ddl_cobertura;
EXECUTE ddl_cobertura;
DEALLOCATE PREPARE ddl_cobertura;

SET @ddl_cobertura = IF(EXISTS(SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'perfiles_trabajador'
      AND CONSTRAINT_NAME = 'ck_perfil_ubicacion_cobertura'),
    'DO 0', 'ALTER TABLE perfiles_trabajador ADD CONSTRAINT ck_perfil_ubicacion_cobertura CHECK (
      (latitud_base IS NULL AND longitud_base IS NULL AND radio_cobertura_km IS NULL)
      OR (latitud_base IS NOT NULL AND longitud_base IS NOT NULL AND radio_cobertura_km IS NOT NULL
        AND latitud_base BETWEEN -90 AND 90 AND longitud_base BETWEEN -180 AND 180
        AND radio_cobertura_km BETWEEN 5 AND 50))');
PREPARE ddl_cobertura FROM @ddl_cobertura;
EXECUTE ddl_cobertura;
DEALLOCATE PREPARE ddl_cobertura;
