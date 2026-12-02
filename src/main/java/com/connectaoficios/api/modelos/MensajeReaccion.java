package com.connectaoficios.api.modelos;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter @Entity
@Table(name="mensaje_reacciones", uniqueConstraints=@UniqueConstraint(name="uk_reaccion_mensaje_usuario", columnNames={"mensaje_id","usuario_id"}))
public class MensajeReaccion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="mensaje_id", nullable=false) private Mensaje mensaje;
    @Column(name="usuario_id", nullable=false) private Integer usuarioId;
    @Column(name="emoji_codigo", nullable=false, length=32) private String emojiCodigo;
    @Column(name="fecha_creacion", nullable=false) private LocalDateTime fechaCreacion;
    @PrePersist void crear() { if (fechaCreacion == null) fechaCreacion = LocalDateTime.now(); }
}
