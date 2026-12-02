package com.connectaoficios.api.repositorios;

import com.connectaoficios.api.modelos.Mensaje;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IMensajeRepository
        extends JpaRepository<Mensaje, Long> {

    String VISIBLE = " and not exists (select o.id from MensajeOculto o where o.mensaje = m and o.usuarioId = :usuarioId)" +
        " and not exists (select e.id from EstadoChatUsuario e where e.conversacion = m.conversacion and e.usuarioId = :usuarioId and m.id <= e.ocultarHastaMensajeId)";

    @Query("select m from Mensaje m where m.conversacion.id=:conversacionId" + VISIBLE + " order by m.fechaEnvio, m.id")
    List<Mensaje> visibles(@Param("conversacionId") Long conversacionId,@Param("usuarioId") Integer usuarioId);

    @Query("select count(m) from Mensaje m where m.id=:mensajeId" + VISIBLE)
    long contarVisible(@Param("mensajeId") Long mensajeId,@Param("usuarioId") Integer usuarioId);

    @Query("select coalesce(max(m.id),0) from Mensaje m where m.conversacion.id=:conversacionId")
    Long ultimoId(@Param("conversacionId") Long conversacionId);

    @Query("select count(m) from Mensaje m where m.conversacion.id=:conversacionId and m.leido=false and m.remitenteId<>:usuarioId" + VISIBLE)
    long contarNoLeidosVisibles(@Param("conversacionId") Long conversacionId,@Param("usuarioId") Integer usuarioId);

    @Query(value="select m from Mensaje m where m.conversacion.id=:conversacionId and (:remitenteId is null or m.remitenteId=:remitenteId) and (:leido is null or m.leido=:leido) and (:texto is null or lower(m.contenido) like lower(concat('%',:texto,'%'))) and (:fechaDesde is null or m.fechaEnvio>=:fechaDesde) and (:fechaHasta is null or m.fechaEnvio<=:fechaHasta)" + VISIBLE,
      countQuery="select count(m) from Mensaje m where m.conversacion.id=:conversacionId and (:remitenteId is null or m.remitenteId=:remitenteId) and (:leido is null or m.leido=:leido) and (:texto is null or lower(m.contenido) like lower(concat('%',:texto,'%'))) and (:fechaDesde is null or m.fechaEnvio>=:fechaDesde) and (:fechaHasta is null or m.fechaEnvio<=:fechaHasta)" + VISIBLE)
    Page<Mensaje> buscarVisibles(@Param("conversacionId") Long conversacionId,@Param("remitenteId") Integer remitenteId,@Param("leido") Boolean leido,@Param("texto") String texto,@Param("fechaDesde") LocalDateTime fechaDesde,@Param("fechaHasta") LocalDateTime fechaHasta,@Param("usuarioId") Integer usuarioId,Pageable pageable);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Mensaje m where m.id = :id")
    java.util.Optional<Mensaje> bloquearPorId(@Param("id") Long id);

    @Query("""
      select m from Mensaje m join fetch m.conversacion c
      where c.id in :ids
        and not exists (select o.id from MensajeOculto o where o.mensaje=m and o.usuarioId=:usuarioId)
        and not exists (select e.id from EstadoChatUsuario e where e.conversacion=c and e.usuarioId=:usuarioId and m.id<=e.ocultarHastaMensajeId)
        and not exists (select m2.id from Mensaje m2 where m2.conversacion = c
        and not exists (select o2.id from MensajeOculto o2 where o2.mensaje=m2 and o2.usuarioId=:usuarioId)
        and not exists (select e2.id from EstadoChatUsuario e2 where e2.conversacion=c and e2.usuarioId=:usuarioId and m2.id<=e2.ocultarHastaMensajeId)
        and (m2.fechaEnvio > m.fechaEnvio or (m2.fechaEnvio = m.fechaEnvio and m2.id > m.id)))
      """)
    List<Mensaje> ultimosPorConversacion(@Param("ids") java.util.Collection<Long> ids, @Param("usuarioId") Integer usuarioId);

    @Query("select m.conversacion.id, count(m) from Mensaje m where m.conversacion.id in :ids and m.leido = false and m.remitenteId <> :usuarioId" + VISIBLE + " group by m.conversacion.id")
    List<Object[]> contarNoLeidosPorConversacion(@Param("ids") java.util.Collection<Long> ids, @Param("usuarioId") Integer usuario);

    List<Mensaje> findByConversacionIdOrderByFechaEnvioAsc(
            Long conversacionId
    );

    long countByConversacionIdAndLeidoFalse(
            Long conversacionId
    );

    @Query("""
            SELECT COUNT(m)
            FROM Mensaje m
            JOIN m.conversacion c
            JOIN c.solicitud s
            WHERE m.leido = false
              AND m.remitenteId <> :usuarioId
              AND (s.clienteId = :usuarioId OR s.trabajadorId = :usuarioId)
              AND NOT EXISTS (select o.id from MensajeOculto o where o.mensaje=m and o.usuarioId=:usuarioId)
              AND NOT EXISTS (select e.id from EstadoChatUsuario e where e.conversacion=c and e.usuarioId=:usuarioId and m.id<=e.ocultarHastaMensajeId)
            """)
    long contarTotalNoLeidos(@Param("usuarioId") Integer usuarioId);

    long countByConversacionIdAndLeidoFalseAndRemitenteIdNot(
            Long conversacionId,
            Integer remitenteId
    );

    @Query(
            value = """
                    SELECT m
                    FROM Mensaje m
                    WHERE m.conversacion.id = :conversacionId
                      AND (
                            :remitenteId IS NULL
                            OR m.remitenteId = :remitenteId
                      )
                      AND (
                            :leido IS NULL
                            OR m.leido = :leido
                      )
                      AND (
                            :texto IS NULL
                            OR LOWER(m.contenido) LIKE LOWER(CONCAT('%', :texto, '%'))
                      )
                      AND (
                            :fechaDesde IS NULL
                            OR m.fechaEnvio >= :fechaDesde
                      )
                      AND (
                            :fechaHasta IS NULL
                            OR m.fechaEnvio <= :fechaHasta
                      )
                    """,
            countQuery = """
                    SELECT COUNT(m)
                    FROM Mensaje m
                    WHERE m.conversacion.id = :conversacionId
                      AND (
                            :remitenteId IS NULL
                            OR m.remitenteId = :remitenteId
                      )
                      AND (
                            :leido IS NULL
                            OR m.leido = :leido
                      )
                      AND (
                            :texto IS NULL
                            OR LOWER(m.contenido) LIKE LOWER(CONCAT('%', :texto, '%'))
                      )
                      AND (
                            :fechaDesde IS NULL
                            OR m.fechaEnvio >= :fechaDesde
                      )
                      AND (
                            :fechaHasta IS NULL
                            OR m.fechaEnvio <= :fechaHasta
                      )
                    """
    )
    Page<Mensaje> buscarConFiltros(
            @Param("conversacionId") Long conversacionId,
            @Param("remitenteId") Integer remitenteId,
            @Param("leido") Boolean leido,
            @Param("texto") String texto,
            @Param("fechaDesde") LocalDateTime fechaDesde,
            @Param("fechaHasta") LocalDateTime fechaHasta,
            Pageable pageable
    );
}
