USE hu06_ensayo;
-- Estado de migración antes de completar coordenadas públicas de prueba.
SELECT COUNT(*) AS perfiles, SUM(verificado) AS verificados, COUNT(latitud_aproximada) AS con_coordenadas FROM perfiles_trabajador;
SELECT (SELECT COUNT(*) FROM servicios) AS servicios, (SELECT COUNT(*) FROM resenas) AS resenas, (SELECT COUNT(*) FROM solicitudes_servicio) AS solicitudes, (SELECT COUNT(*) FROM conversaciones) AS conversaciones;
SELECT INDEX_NAME FROM information_schema.statistics WHERE table_schema='hu06_ensayo' AND INDEX_NAME LIKE 'idx_hu06_%' GROUP BY INDEX_NAME ORDER BY INDEX_NAME;
UPDATE perfiles_trabajador SET verificado=TRUE, latitud_aproximada=13.7, longitud_aproximada=-89.7 WHERE id=1;
UPDATE perfiles_trabajador SET latitud_aproximada=13.8, longitud_aproximada=-89.7 WHERE id=2;
SELECT p.trabajador_id, MIN(s.tarifa_minima) AS precio_desde, AVG(r.calificacion) AS promedio FROM perfiles_trabajador p JOIN servicios s ON s.perfil_trabajador_id=p.id LEFT JOIN resenas r ON r.perfil_trabajador_id=p.id WHERE p.verificado=TRUE AND s.categoria_id=1 GROUP BY p.trabajador_id;
SELECT trabajador_id, 6371.0088*2*ASIN(SQRT(LEAST(1.0,POWER(SIN(RADIANS(latitud_aproximada-13.7)/2),2)+COS(RADIANS(13.7))*COS(RADIANS(latitud_aproximada))*POWER(SIN(RADIANS(longitud_aproximada+89.7)/2),2)))) AS distancia_km FROM perfiles_trabajador WHERE latitud_aproximada IS NOT NULL ORDER BY distancia_km;
-- Misma forma de agregacion y filtro de la consulta compartida, sin N+1.
SELECT * FROM (
 SELECT p.trabajador_id, p.foto_url, p.oficio_principal, sv.categoria_id, c.nombre, r.promedio,
 COALESCE(r.cantidad,0), sv.precio, sv.disponible, p.verificado, z.departamento, z.municipio,
 p.latitud_aproximada, p.longitud_aproximada,
 CASE WHEN p.latitud_aproximada IS NULL OR p.longitud_aproximada IS NULL THEN NULL ELSE
 6371.0088*2*ASIN(SQRT(LEAST(1.0,POWER(SIN(RADIANS(p.latitud_aproximada-13.7)/2),2)+COS(RADIANS(13.7))*COS(RADIANS(p.latitud_aproximada))*POWER(SIN(RADIANS(p.longitud_aproximada+89.7)/2),2)))) END AS distancia
 FROM perfiles_trabajador p
 JOIN (SELECT s.perfil_trabajador_id, MIN(s.categoria_id) categoria_id, MIN(s.tarifa_minima) precio,
 MAX(CASE WHEN EXISTS (SELECT 1 FROM disponibilidades_servicio d WHERE d.servicio_id=s.id AND d.activo=TRUE) THEN 1 ELSE 0 END) disponible
 FROM servicios s WHERE s.estado='ACTIVO' AND s.eliminado=FALSE AND s.categoria_id=1 GROUP BY s.perfil_trabajador_id) sv ON sv.perfil_trabajador_id=p.id
 JOIN categorias c ON c.id=sv.categoria_id LEFT JOIN zonas_cobertura z ON z.id=p.zona_principal_id
 LEFT JOIN (SELECT perfil_trabajador_id, AVG(calificacion) promedio, COUNT(*) cantidad FROM resenas GROUP BY perfil_trabajador_id) r ON r.perfil_trabajador_id=p.id
 WHERE p.verificado=TRUE AND r.promedio>=4 AND sv.disponible=1
) resultados WHERE distancia<=10 ORDER BY distancia, trabajador_id LIMIT 20;
