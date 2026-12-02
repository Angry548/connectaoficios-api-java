package com.connectaoficios.api.repositorios;

import com.connectaoficios.api.enums.DiaSemana;
import com.connectaoficios.api.enums.EstadoServicio;
import com.connectaoficios.api.modelos.Servicio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface IServicioRepository
        extends JpaRepository<Servicio, Long> {

    @Query("""
            SELECT DISTINCT s FROM Servicio s
            JOIN FETCH s.perfilTrabajador
            LEFT JOIN FETCH s.zonasCobertura
            WHERE s.id IN :ids AND s.eliminado = false AND s.estado = :estado
            """)
    List<Servicio> buscarParaCobertura(@Param("ids") Set<Long> ids, @Param("estado") EstadoServicio estado);

    @Query("""
            SELECT s FROM Servicio s
            WHERE s.perfilTrabajador.trabajadorId = :trabajadorId AND s.eliminado = false
                AND s.radioCoberturaKm IS NOT NULL
            ORDER BY s.titulo, s.id
            """)
    List<Servicio> buscarCoberturasPropias(@Param("trabajadorId") Integer trabajadorId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Servicio s where s.id = :id")
    Optional<Servicio> bloquearPorId(@Param("id") Long id);

    Optional<Servicio> findByIdAndEliminadoFalse(
            Long id
    );

    List<Servicio>
    findAllByEliminadoFalseOrderByFechaCreacionDesc();

    List<Servicio>
    findAllByEliminadoFalseAndEstadoOrderByFechaCreacionDesc(
            EstadoServicio estado
    );

    List<Servicio>
    findAllByPerfilTrabajadorIdAndEliminadoFalseOrderByFechaCreacionDesc(
            Long perfilTrabajadorId
    );

    List<Servicio>
    findAllByCategoriaIdAndEliminadoFalseOrderByFechaCreacionDesc(
            Long categoriaId
    );

    Page<Servicio>
    findAllByEliminadoFalseAndEstado(
            EstadoServicio estado,
            Pageable pageable
    );

    Page<Servicio>
    findAllByPerfilTrabajadorIdAndEliminadoFalse(
            Long perfilTrabajadorId,
            Pageable pageable
    );

    Page<Servicio>
    findAllByCategoriaIdAndEliminadoFalse(
            Long categoriaId,
            Pageable pageable
    );

    @Query("""
            SELECT DISTINCT s
            FROM Servicio s
            JOIN s.zonasCobertura z
            WHERE s.eliminado = false
              AND z.id = :zonaId
            ORDER BY s.fechaCreacion DESC
            """)
    List<Servicio> findAllByZonaCoberturaId(
            @Param("zonaId") Long zonaId
    );

    @Query(
            value = """
                    SELECT DISTINCT s
                    FROM Servicio s
                    JOIN s.zonasCobertura z
                    WHERE s.eliminado = false
                      AND z.id = :zonaId
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT s.id)
                    FROM Servicio s
                    JOIN s.zonasCobertura z
                    WHERE s.eliminado = false
                      AND z.id = :zonaId
                    """
    )
    Page<Servicio> findAllByZonaCoberturaId(
            @Param("zonaId") Long zonaId,
            Pageable pageable
    );

    @Query("""
            SELECT DISTINCT s
            FROM Servicio s
            LEFT JOIN s.zonasCobertura z
            LEFT JOIN DisponibilidadServicio d
                ON d.servicio.id = s.id
            WHERE s.eliminado = false
              AND (:categoriaId IS NULL OR s.categoria.id = :categoriaId)
              AND (:zonaId IS NULL OR z.id = :zonaId)
              AND (
                    :diaSemana IS NULL
                    OR (
                        d.diaSemana = :diaSemana
                        AND d.activo = true
                    )
                  )
              AND (
                    :tarifaMinima IS NULL
                    OR s.tarifaMinima >= :tarifaMinima
                  )
              AND (
                    :tarifaMaxima IS NULL
                    OR s.tarifaMinima <= :tarifaMaxima
                  )
            ORDER BY s.fechaCreacion DESC
            """)
    List<Servicio> buscarConFiltros(
            @Param("categoriaId") Long categoriaId,
            @Param("zonaId") Long zonaId,
            @Param("diaSemana") DiaSemana diaSemana,
            @Param("tarifaMinima") BigDecimal tarifaMinima,
            @Param("tarifaMaxima") BigDecimal tarifaMaxima
    );

    record Busqueda(String texto, Long perfilTrabajadorId, Long categoriaId, Long zonaId,
                    boolean filtroTerritorial, List<Long> zonasTerritoriales, List<Long> centrosTerritoriales,
                    BigDecimal calificacionMinima, BigDecimal latitud, BigDecimal longitud,
                    Double terminoDistanciaMaxima, DiaSemana diaSemana, EstadoServicio estado,
                    BigDecimal tarifaMinima, BigDecimal tarifaMaxima) {}

    String ORIGEN_BUSQUEDA = """
            FROM Servicio s
            LEFT JOIN s.zonasCobertura z
            LEFT JOIN DisponibilidadServicio d ON d.servicio.id = s.id
            """;

    String TIENE_CENTRO = """
            s.latitudCobertura BETWEEN -90 AND 90
            AND s.longitudCobertura BETWEEN -180 AND 180
            AND s.radioCoberturaKm BETWEEN 5 AND 50
            """;

    String TERMINO_HAVERSINE = """
            POWER(SIN(RADIANS(s.latitudCobertura - :#{#f.latitud()}) / 2), 2)
                + COS(RADIANS(:#{#f.latitud()})) * COS(RADIANS(s.latitudCobertura))
                * POWER(SIN(RADIANS(s.longitudCobertura - :#{#f.longitud()}) / 2), 2)
            """;

    String FILTROS_BUSQUEDA = """
            WHERE s.eliminado = false
              AND (:#{#f.texto()} IS NULL
                   OR LOWER(s.titulo) LIKE LOWER(CONCAT('%', :#{#f.texto()}, '%'))
                   OR LOWER(s.descripcion) LIKE LOWER(CONCAT('%', :#{#f.texto()}, '%')))
              AND (:#{#f.perfilTrabajadorId()} IS NULL OR s.perfilTrabajador.id = :#{#f.perfilTrabajadorId()})
              AND (:#{#f.categoriaId()} IS NULL OR s.categoria.id = :#{#f.categoriaId()})
              AND (:#{#f.zonaId()} IS NULL OR z.id = :#{#f.zonaId()})
              AND (:#{#f.filtroTerritorial()} = false OR z.id IN :#{#f.zonasTerritoriales()} OR s.id IN :#{#f.centrosTerritoriales()})
              AND (:#{#f.calificacionMinima()} IS NULL OR EXISTS (
                  SELECT 1 FROM ReputacionTrabajador r
                  WHERE r.perfilTrabajador.id = s.perfilTrabajador.id
                    AND r.totalResenas > 0 AND r.promedioCalificacion >= :#{#f.calificacionMinima()}
              ))
              AND (:#{#f.terminoDistanciaMaxima()} IS NULL OR (
            """ + TIENE_CENTRO + " AND (" + TERMINO_HAVERSINE + """
                      ) <= :#{#f.terminoDistanciaMaxima()}
              ))
              AND (:#{#f.diaSemana()} IS NULL OR (d.diaSemana = :#{#f.diaSemana()} AND d.activo = true))
              AND (:#{#f.estado()} IS NULL OR s.estado = :#{#f.estado()})
              AND (:#{#f.tarifaMinima()} IS NULL OR s.tarifaMinima >= :#{#f.tarifaMinima()})
              AND (:#{#f.tarifaMaxima()} IS NULL OR s.tarifaMinima <= :#{#f.tarifaMaxima()})
            """;

    @Query(
            value = "SELECT DISTINCT s " + ORIGEN_BUSQUEDA + FILTROS_BUSQUEDA,
            countQuery = "SELECT COUNT(DISTINCT s.id) " + ORIGEN_BUSQUEDA + FILTROS_BUSQUEDA
    )
    Page<Servicio> buscarConFiltrosPaginado(@Param("f") Busqueda busqueda, Pageable pageable);

    interface ServicioCartografico {
        Long getServicioId();
        Integer getTrabajadorId();
        String getTitulo();
        String getFotoUrl();
        BigDecimal getTarifaMinima();
        BigDecimal getCalificacion();
        Double getTerminoDistancia();
        Long getZonaId();
        String getDepartamentoZona();
        String getMunicipioZona();
        String getLocalidadZona();
        String getLocalidadCentro();
    }

    @Query("""
            SELECT DISTINCT s.id AS servicioId, s.perfilTrabajador.trabajadorId AS trabajadorId,
                   s.titulo AS titulo, s.perfilTrabajador.fotoUrl AS fotoUrl, s.tarifaMinima AS tarifaMinima,
                   reputacion.promedioCalificacion AS calificacion,
                   CASE WHEN z.activo = true THEN z.id ELSE NULL END AS zonaId,
                   z.departamento AS departamentoZona, z.municipio AS municipioZona, z.localidad AS localidadZona,
                   CASE WHEN
            """ + TIENE_CENTRO + """
                   THEN s.localidadCobertura ELSE NULL END AS localidadCentro,
                   CASE WHEN :#{#f.terminoDistanciaMaxima()} IS NOT NULL THEN
            """ + TERMINO_HAVERSINE + """
                   ELSE NULL END AS terminoDistancia
            """ + ORIGEN_BUSQUEDA + """
            LEFT JOIN ReputacionTrabajador reputacion
                ON reputacion.perfilTrabajador.id = s.perfilTrabajador.id AND reputacion.totalResenas > 0
            """ + FILTROS_BUSQUEDA + " ORDER BY s.id")
    List<ServicioCartografico> buscarParaMapa(@Param("f") Busqueda busqueda);

    interface CentroTerritorial {
        Long getId();
        String getLocalidad();
    }

    @Query("""
            SELECT s.id AS id, s.localidadCobertura AS localidad
            FROM Servicio s
            WHERE s.eliminado = false
              AND (:estado IS NULL OR s.estado = :estado)
              AND (:categoriaId IS NULL OR s.categoria.id = :categoriaId)
              AND (:perfilId IS NULL OR s.perfilTrabajador.id = :perfilId)
              AND s.localidadCobertura IS NOT NULL
              AND s.latitudCobertura BETWEEN -90 AND 90
              AND s.longitudCobertura BETWEEN -180 AND 180
              AND s.radioCoberturaKm BETWEEN 5 AND 50
            """)
    List<CentroTerritorial> buscarReferenciasTerritoriales(@Param("estado") EstadoServicio estado,
                                                         @Param("categoriaId") Long categoriaId,
                                                         @Param("perfilId") Long perfilId);

    @Query("""
            SELECT s
            FROM Servicio s
            WHERE s.eliminado = false
              AND s.estado = :estado
              AND (
                    LOWER(s.titulo)
                        LIKE LOWER(CONCAT('%', :texto, '%'))
                    OR LOWER(s.descripcion)
                        LIKE LOWER(CONCAT('%', :texto, '%'))
                  )
            ORDER BY s.titulo ASC
            """)
    List<Servicio> buscarParaAutocomplete(
            @Param("texto") String texto,
            @Param("estado") EstadoServicio estado,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT s
                    FROM Servicio s
                    JOIN s.perfilTrabajador p
                    JOIN s.categoria c
                    WHERE s.eliminado = false
                      AND (
                            :texto IS NULL
                            OR LOWER(s.titulo)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                            OR LOWER(s.descripcion)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                          )
                      AND (
                            :trabajadorId IS NULL
                            OR p.trabajadorId = :trabajadorId
                          )
                      AND (
                            :categoriaId IS NULL
                            OR c.id = :categoriaId
                          )
                      AND (
                            :estado IS NULL
                            OR s.estado = :estado
                          )
                    """,
            countQuery = """
                    SELECT COUNT(s)
                    FROM Servicio s
                    JOIN s.perfilTrabajador p
                    JOIN s.categoria c
                    WHERE s.eliminado = false
                      AND (
                            :texto IS NULL
                            OR LOWER(s.titulo)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                            OR LOWER(s.descripcion)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                          )
                      AND (
                            :trabajadorId IS NULL
                            OR p.trabajadorId = :trabajadorId
                          )
                      AND (
                            :categoriaId IS NULL
                            OR c.id = :categoriaId
                          )
                      AND (
                            :estado IS NULL
                            OR s.estado = :estado
                          )
                    """
    )
    Page<Servicio> buscarParaAdministracion(
            @Param("texto") String texto,
            @Param("trabajadorId") Integer trabajadorId,
            @Param("categoriaId") Long categoriaId,
            @Param("estado") EstadoServicio estado,
            Pageable pageable
    );
}
