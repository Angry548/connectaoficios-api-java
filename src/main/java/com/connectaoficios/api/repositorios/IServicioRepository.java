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

    @Query(
            value = """
                    SELECT DISTINCT s
                    FROM Servicio s
                    LEFT JOIN s.zonasCobertura z
                    LEFT JOIN DisponibilidadServicio d
                        ON d.servicio.id = s.id
                    WHERE s.eliminado = false
                      AND (
                            :texto IS NULL
                            OR LOWER(s.titulo)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                            OR LOWER(s.descripcion)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                          )
                      AND (
                            :perfilTrabajadorId IS NULL
                            OR s.perfilTrabajador.id =
                               :perfilTrabajadorId
                          )
                      AND (
                            :categoriaId IS NULL
                            OR s.categoria.id = :categoriaId
                          )
                      AND (
                            :zonaId IS NULL
                            OR z.id = :zonaId
                          )
                      AND (
                            :diaSemana IS NULL
                            OR (
                                d.diaSemana = :diaSemana
                                AND d.activo = true
                            )
                          )
                      AND (
                            :estado IS NULL
                            OR s.estado = :estado
                          )
                      AND (
                            :tarifaMinima IS NULL
                            OR s.tarifaMinima >= :tarifaMinima
                          )
                      AND (
                            :tarifaMaxima IS NULL
                            OR s.tarifaMinima <= :tarifaMaxima
                          )
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT s.id)
                    FROM Servicio s
                    LEFT JOIN s.zonasCobertura z
                    LEFT JOIN DisponibilidadServicio d
                        ON d.servicio.id = s.id
                    WHERE s.eliminado = false
                      AND (
                            :texto IS NULL
                            OR LOWER(s.titulo)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                            OR LOWER(s.descripcion)
                                LIKE LOWER(CONCAT('%', :texto, '%'))
                          )
                      AND (
                            :perfilTrabajadorId IS NULL
                            OR s.perfilTrabajador.id =
                               :perfilTrabajadorId
                          )
                      AND (
                            :categoriaId IS NULL
                            OR s.categoria.id = :categoriaId
                          )
                      AND (
                            :zonaId IS NULL
                            OR z.id = :zonaId
                          )
                      AND (
                            :diaSemana IS NULL
                            OR (
                                d.diaSemana = :diaSemana
                                AND d.activo = true
                            )
                          )
                      AND (
                            :estado IS NULL
                            OR s.estado = :estado
                          )
                      AND (
                            :tarifaMinima IS NULL
                            OR s.tarifaMinima >= :tarifaMinima
                          )
                      AND (
                            :tarifaMaxima IS NULL
                            OR s.tarifaMinima <= :tarifaMaxima
                          )
                    """
    )
    Page<Servicio> buscarConFiltrosPaginado(
            @Param("texto") String texto,
            @Param("perfilTrabajadorId")
            Long perfilTrabajadorId,
            @Param("categoriaId") Long categoriaId,
            @Param("zonaId") Long zonaId,
            @Param("diaSemana") DiaSemana diaSemana,
            @Param("estado") EstadoServicio estado,
            @Param("tarifaMinima") BigDecimal tarifaMinima,
            @Param("tarifaMaxima") BigDecimal tarifaMaxima,
            Pageable pageable
    );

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
