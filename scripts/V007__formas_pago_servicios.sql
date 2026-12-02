-- MySQL 8.0.16 o posterior. Seleccionar el esquema correcto antes de ejecutar.
-- Aplicar una vez, antes de desplegar Java. Realizar una copia previa.
-- Cada ALTER es independiente y hace commit implícito. No usar --force.
ALTER TABLE servicios
    ADD COLUMN acepta_efectivo BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN acepta_transferencia BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT chk_servicios_formas_pago CHECK (
        acepta_efectivo IN (0, 1) AND acepta_transferencia IN (0, 1)
        AND (acepta_efectivo = 1 OR acepta_transferencia = 1)
    );

ALTER TABLE solicitudes_servicio
    ADD COLUMN forma_pago VARCHAR(20) NULL,
    ADD CONSTRAINT chk_solicitudes_forma_pago CHECK (
        forma_pago IS NULL OR CAST(forma_pago AS BINARY) IN ('EFECTIVO', 'TRANSFERENCIA')
    );
