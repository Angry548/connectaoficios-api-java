-- Solo para un servidor MySQL aislado y nuevo, nunca defaultdb.
CREATE DATABASE hu06_ensayo;
USE hu06_ensayo;
CREATE TABLE zonas_cobertura (id BIGINT PRIMARY KEY, departamento VARCHAR(100), municipio VARCHAR(100));
CREATE TABLE categorias (id BIGINT PRIMARY KEY, nombre VARCHAR(100));
CREATE TABLE perfiles_trabajador (id BIGINT PRIMARY KEY, trabajador_id INT NOT NULL, oficio_principal VARCHAR(100), foto_url VARCHAR(500), zona_principal_id BIGINT, FOREIGN KEY (zona_principal_id) REFERENCES zonas_cobertura(id));
CREATE TABLE servicios (id BIGINT PRIMARY KEY, perfil_trabajador_id BIGINT NOT NULL, categoria_id BIGINT NOT NULL, tarifa_minima DECIMAL(10,2), tarifa_maxima DECIMAL(10,2), estado VARCHAR(20), eliminado BOOLEAN, FOREIGN KEY (perfil_trabajador_id) REFERENCES perfiles_trabajador(id), FOREIGN KEY (categoria_id) REFERENCES categorias(id));
CREATE TABLE disponibilidades_servicio (id BIGINT PRIMARY KEY, servicio_id BIGINT NOT NULL, activo BOOLEAN, FOREIGN KEY (servicio_id) REFERENCES servicios(id));
CREATE TABLE resenas (id BIGINT PRIMARY KEY, perfil_trabajador_id BIGINT NOT NULL, calificacion INT, FOREIGN KEY (perfil_trabajador_id) REFERENCES perfiles_trabajador(id));
CREATE TABLE solicitudes_servicio (id BIGINT PRIMARY KEY, servicio_id BIGINT, FOREIGN KEY (servicio_id) REFERENCES servicios(id));
CREATE TABLE conversaciones (id BIGINT PRIMARY KEY, solicitud_id BIGINT, FOREIGN KEY (solicitud_id) REFERENCES solicitudes_servicio(id));
INSERT INTO zonas_cobertura VALUES (1,'Sonsonate','Nahuizalco'),(2,'Santa Ana','Santa Ana');
INSERT INTO categorias VALUES (1,'Electricidad'),(2,'Pintura');
INSERT INTO perfiles_trabajador VALUES (1,101,'Electricista',NULL,1),(2,102,'Pintor',NULL,2),(3,103,'Electricista',NULL,1);
INSERT INTO servicios VALUES (1,1,1,10,20,'ACTIVO',FALSE),(2,1,1,15,30,'ACTIVO',FALSE),(3,2,2,30,40,'ACTIVO',FALSE),(4,3,1,20,30,'ACTIVO',FALSE);
INSERT INTO disponibilidades_servicio VALUES (1,1,TRUE);
INSERT INTO resenas VALUES (1,1,5),(2,1,4);
INSERT INTO solicitudes_servicio VALUES (1,1);
INSERT INTO conversaciones VALUES (1,1);
