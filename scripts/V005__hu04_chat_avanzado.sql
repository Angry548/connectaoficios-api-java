-- HU-04 ampliado: aplicar solo despues de HU-03 y V004, previa copia y ensayo aislado.
-- MySQL DDL realiza commits implicitos.
CREATE TABLE mensaje_reacciones (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 mensaje_id BIGINT NOT NULL,
 usuario_id INT NOT NULL,
 emoji_codigo VARCHAR(32) NOT NULL,
 fecha_creacion DATETIME(6) NOT NULL,
 CONSTRAINT fk_reaccion_mensaje FOREIGN KEY (mensaje_id) REFERENCES mensajes(id),
 CONSTRAINT uk_reaccion_mensaje_usuario UNIQUE (mensaje_id, usuario_id)
) ENGINE=InnoDB;

ALTER TABLE mensajes ADD COLUMN reenviado BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE mensajes ADD COLUMN eliminado_para_todos BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN fecha_eliminacion DATETIME(6) NULL;

CREATE TABLE mensajes_ocultos_usuario (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 mensaje_id BIGINT NOT NULL,
 usuario_id INT NOT NULL,
 fecha_ocultamiento DATETIME(6) NOT NULL,
 CONSTRAINT fk_oculto_mensaje FOREIGN KEY (mensaje_id) REFERENCES mensajes(id),
 CONSTRAINT uk_oculto_mensaje_usuario UNIQUE (mensaje_id, usuario_id),
 INDEX idx_oculto_usuario_mensaje (usuario_id, mensaje_id)
) ENGINE=InnoDB;
CREATE TABLE estado_chat_usuario (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 conversacion_id BIGINT NOT NULL,
 usuario_id INT NOT NULL,
 ocultar_hasta_mensaje_id BIGINT NOT NULL DEFAULT 0,
 fecha_actualizacion DATETIME(6) NOT NULL,
 CONSTRAINT fk_estado_chat_conversacion FOREIGN KEY (conversacion_id) REFERENCES conversaciones(id),
 CONSTRAINT uk_estado_chat_usuario UNIQUE (conversacion_id, usuario_id)
) ENGINE=InnoDB;

CREATE TABLE enlaces_mensaje (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 mensaje_id BIGINT NOT NULL,
 url VARCHAR(2048) NOT NULL,
 url_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 fecha_creacion DATETIME(6) NOT NULL,
 CONSTRAINT fk_enlace_mensaje FOREIGN KEY (mensaje_id) REFERENCES mensajes(id),
 CONSTRAINT uk_enlace_mensaje_hash UNIQUE (mensaje_id,url_hash)
) ENGINE=InnoDB;
