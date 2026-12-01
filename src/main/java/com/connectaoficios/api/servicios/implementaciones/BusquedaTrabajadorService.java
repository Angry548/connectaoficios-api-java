package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.busqueda.*;
import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class BusquedaTrabajadorService {
    private final EntityManager em;
    public BusquedaTrabajadorService(EntityManager em) { this.em = em; }

    @Transactional(readOnly = true)
    public PaginaSalida<TrabajadorBusquedaSalida> buscar(BusquedaTrabajadorFiltro f, boolean mapa) {
        validar(f);
        Map<String,Object> params = new LinkedHashMap<>();
        StringBuilder servicios = new StringBuilder("s.estado = 'ACTIVO' AND s.eliminado = false");
        if (f.getCategoriaId() != null) { servicios.append(" AND s.categoria_id = :categoriaId"); params.put("categoriaId", f.getCategoriaId()); }
        if (f.getPrecioMin() != null) { servicios.append(" AND s.tarifa_minima >= :precioMin"); params.put("precioMin", f.getPrecioMin()); }
        if (f.getPrecioMax() != null) { servicios.append(" AND s.tarifa_minima <= :precioMax"); params.put("precioMax", f.getPrecioMax()); }
        String distancia = "NULL";
        if (f.getLatitud() != null) {
            params.put("latitud", f.getLatitud()); params.put("longitud", f.getLongitud());
            distancia = "CASE WHEN p.latitud_aproximada IS NULL OR p.longitud_aproximada IS NULL THEN NULL ELSE "
                + "6371.0088 * 2 * ASIN(SQRT(LEAST(1.0, POWER(SIN(RADIANS(p.latitud_aproximada - :latitud) / 2), 2) + COS(RADIANS(:latitud)) * COS(RADIANS(p.latitud_aproximada)) * POWER(SIN(RADIANS(p.longitud_aproximada - :longitud) / 2), 2)))) END";
        }
        StringBuilder filtros = new StringBuilder(" WHERE 1=1");
        texto(filtros, params, "oficio", "p.oficio_principal", f.getOficio());
        texto(filtros, params, "departamento", "z.departamento", f.getDepartamento());
        texto(filtros, params, "distrito", "z.municipio", f.getDistrito());
        if (f.getVerificado() != null) { filtros.append(" AND p.verificado = :verificado"); params.put("verificado", f.getVerificado()); }
        if (f.getCalificacionMin() != null) { filtros.append(" AND r.promedio >= :calificacionMin"); params.put("calificacionMin", f.getCalificacionMin()); }
        if (f.getDisponible() != null) { filtros.append(" AND sv.disponible = :disponible"); params.put("disponible", f.getDisponible() ? 1 : 0); }
        if (mapa) filtros.append(" AND p.latitud_aproximada IS NOT NULL AND p.longitud_aproximada IS NOT NULL");
        String base = "SELECT p.trabajador_id, p.foto_url, p.oficio_principal, sv.categoria_id, c.nombre, r.promedio, "
                + "COALESCE(r.cantidad,0), sv.precio, sv.disponible, p.verificado, z.departamento, z.municipio, "
                + "p.latitud_aproximada, p.longitud_aproximada, " + distancia + " AS distancia "
                + "FROM perfiles_trabajador p JOIN (SELECT s.perfil_trabajador_id, MIN(s.categoria_id) categoria_id, "
                + "MIN(s.tarifa_minima) precio, MAX(CASE WHEN EXISTS (SELECT 1 FROM disponibilidades_servicio d WHERE d.servicio_id=s.id AND d.activo=true) THEN 1 ELSE 0 END) disponible "
                + "FROM servicios s WHERE " + servicios + " GROUP BY s.perfil_trabajador_id) sv ON sv.perfil_trabajador_id=p.id "
                + "JOIN categorias c ON c.id=sv.categoria_id LEFT JOIN zonas_cobertura z ON z.id=p.zona_principal_id "
                + "LEFT JOIN (SELECT perfil_trabajador_id, AVG(calificacion) promedio, COUNT(*) cantidad FROM resenas GROUP BY perfil_trabajador_id) r ON r.perfil_trabajador_id=p.id" + filtros;
        String seleccion = "SELECT * FROM (" + base + ") resultados WHERE 1=1";
        if (f.getDistanciaMaxKm() != null) { seleccion += " AND distancia <= :radio"; params.put("radio", f.getDistanciaMaxKm()); }
        Query count = em.createNativeQuery("SELECT COUNT(*) FROM (" + seleccion + ") conteo");
        asignar(count, params);
        long total = ((Number) count.getSingleResult()).longValue();
        String orden = switch (f.getOrden()) {
            case "DISTANCIA" -> " CASE WHEN distancia IS NULL THEN 1 ELSE 0 END, distancia ASC";
            case "CALIFICACION" -> " CASE WHEN promedio IS NULL THEN 1 ELSE 0 END, promedio DESC";
            case "PRECIO_ASC" -> " precio ASC";
            case "PRECIO_DESC" -> " precio DESC";
            default -> " trabajador_id ASC";
        };
        Query query = em.createNativeQuery(seleccion + " ORDER BY" + orden + ", trabajador_id ASC");
        asignar(query, params);
        int size = mapa ? 500 : f.getTamano();
        int page = mapa ? 0 : f.getPagina();
        query.setFirstResult(Math.multiplyExact(page, size)); query.setMaxResults(size);
        @SuppressWarnings("unchecked") List<Object[]> rows = query.getResultList();
        List<TrabajadorBusquedaSalida> resultados = rows.stream().map(this::convertir).toList();
        return PaginaSalida.desde(new PageImpl<>(resultados, PageRequest.of(page, size), total));
    }

    private static void texto(StringBuilder sql, Map<String,Object> params, String key, String columna, String valor) {
        if (valor != null && !valor.isBlank()) { sql.append(" AND LOWER(TRIM(").append(columna).append(")) = :").append(key); params.put(key, valor.trim().toLowerCase(Locale.ROOT)); }
    }
    private static void asignar(Query q, Map<String,Object> params) { params.forEach(q::setParameter); }
    private TrabajadorBusquedaSalida convertir(Object[] r) {
        return new TrabajadorBusquedaSalida(((Number)r[0]).intValue(), (String)r[1], (String)r[2], ((Number)r[3]).longValue(), (String)r[4],
                r[5] == null ? null : ((Number)r[5]).doubleValue(), ((Number)r[6]).longValue(), (BigDecimal)r[7],
                ((Number)r[8]).intValue() != 0, r[9] instanceof Boolean b ? b : ((Number)r[9]).intValue() != 0,
                (String)r[10], (String)r[11], (BigDecimal)r[12], (BigDecimal)r[13], r[14] == null ? null : ((Number)r[14]).doubleValue());
    }
    private static void validar(BusquedaTrabajadorFiltro f) {
        if (f.getCategoriaId() != null && f.getCategoriaId() <= 0) error("categoriaId inválido");
        if (f.getPagina() < 0 || f.getTamano() < 1 || f.getTamano() > 100 || (long)f.getPagina()*f.getTamano() > Integer.MAX_VALUE) error("Paginación inválida");
        if (f.getCalificacionMin() != null && (f.getCalificacionMin().signum() < 0 || f.getCalificacionMin().compareTo(BigDecimal.valueOf(5)) > 0)) error("Calificación inválida");
        if ((f.getPrecioMin() != null && f.getPrecioMin().signum() < 0) || (f.getPrecioMax() != null && f.getPrecioMax().signum() < 0) || (f.getPrecioMin()!=null && f.getPrecioMax()!=null && f.getPrecioMin().compareTo(f.getPrecioMax())>0)) error("Rango de precio inválido");
        if ((f.getLatitud()==null) != (f.getLongitud()==null)) error("Se requieren latitud y longitud juntas");
        if (f.getLatitud()!=null && (!Double.isFinite(f.getLatitud()) || !Double.isFinite(f.getLongitud()) || Math.abs(f.getLatitud())>90 || Math.abs(f.getLongitud())>180)) error("Coordenadas inválidas");
        if (f.getDistanciaMaxKm()!=null && (f.getLatitud()==null || !Double.isFinite(f.getDistanciaMaxKm()) || f.getDistanciaMaxKm()<=0 || f.getDistanciaMaxKm()>20000)) error("Radio inválido o sin coordenadas");
        if (f.getOrden()==null || !Set.of("RELEVANCIA","DISTANCIA","CALIFICACION","PRECIO_ASC","PRECIO_DESC").contains(f.getOrden())) error("Orden inválido");
        if ("DISTANCIA".equals(f.getOrden()) && f.getLatitud()==null) error("El orden por distancia requiere coordenadas");
    }
    private static void error(String mensaje) { throw new ReglaNegocioException(mensaje); }
}
