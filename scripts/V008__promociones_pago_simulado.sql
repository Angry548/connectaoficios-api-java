-- MySQL 8.0.16+. Confirmar el esquema y respaldar antes de aplicar una sola vez.
-- Aplicar antes de desplegar Java. Cada ALTER hace commit implícito. No usar --force.
ALTER TABLE planes_promocion
    ADD COLUMN porcentaje_comision DECIMAL(5,2) NOT NULL DEFAULT 10.00,
    ADD CONSTRAINT chk_plan_porcentaje_comision CHECK (porcentaje_comision BETWEEN 0 AND 100);

ALTER TABLE promociones
    ADD COLUMN precio_base DECIMAL(10,2) NULL,
    ADD COLUMN porcentaje_comision DECIMAL(5,2) NULL,
    ADD COLUMN importe_comision DECIMAL(10,2) NULL,
    ADD COLUMN duracion_acordada_dias INT NULL;

ALTER TABLE transacciones_pago
    ADD COLUMN precio_base DECIMAL(10,2) NULL,
    ADD COLUMN porcentaje_comision DECIMAL(5,2) NULL,
    ADD COLUMN importe_comision DECIMAL(10,2) NULL,
    ADD COLUMN metodo_simulado VARCHAR(25) NULL,
    ADD COLUMN simulada BOOLEAN NULL;
