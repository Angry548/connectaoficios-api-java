-- Coordenadas publicas aproximadas; nunca introducir domicilios exactos.
ALTER TABLE perfiles_trabajador
    ADD COLUMN verificado BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN latitud_aproximada DECIMAL(9,6) NULL,
    ADD COLUMN longitud_aproximada DECIMAL(9,6) NULL,
    ADD CONSTRAINT chk_perfil_ubicacion_publica CHECK (
      (latitud_aproximada IS NULL AND longitud_aproximada IS NULL) OR
      (latitud_aproximada IS NOT NULL AND longitud_aproximada IS NOT NULL
       AND latitud_aproximada BETWEEN -90 AND 90
       AND longitud_aproximada BETWEEN -180 AND 180)
    );
CREATE INDEX idx_hu06_perfil_verificado_zona ON perfiles_trabajador (verificado, zona_principal_id);
CREATE INDEX idx_hu06_servicio_busqueda ON servicios (perfil_trabajador_id, estado, eliminado, categoria_id, tarifa_minima);
CREATE INDEX idx_hu06_disponibilidad ON disponibilidades_servicio (servicio_id, activo);
CREATE INDEX idx_hu06_resena_perfil ON resenas (perfil_trabajador_id, calificacion);
