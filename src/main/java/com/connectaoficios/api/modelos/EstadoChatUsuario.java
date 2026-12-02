package com.connectaoficios.api.modelos;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;import lombok.Setter;
@Getter @Setter @Entity @Table(name="estado_chat_usuario",uniqueConstraints=@UniqueConstraint(name="uk_estado_chat_usuario",columnNames={"conversacion_id","usuario_id"}))
public class EstadoChatUsuario {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="conversacion_id",nullable=false) private Conversacion conversacion;
 @Column(name="usuario_id",nullable=false) private Integer usuarioId;
 @Column(name="ocultar_hasta_mensaje_id",nullable=false) private Long ocultarHastaMensajeId;
 @Column(name="fecha_actualizacion",nullable=false) private LocalDateTime fechaActualizacion;
}
