-- Migracion aditiva. Seleccionar previamente la base autorizada y ejecutar sin --force.
SET @ddl_localidad_base = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'perfiles_trabajador'
      AND COLUMN_NAME = 'localidad_base'),
    'SELECT 1', 'ALTER TABLE perfiles_trabajador ADD COLUMN localidad_base VARCHAR(180) NULL');
PREPARE ddl_localidad_base FROM @ddl_localidad_base;
EXECUTE ddl_localidad_base;
DEALLOCATE PREPARE ddl_localidad_base;
