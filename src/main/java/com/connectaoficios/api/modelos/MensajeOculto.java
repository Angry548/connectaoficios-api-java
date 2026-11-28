package com.connectaoficios.api.modelos;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;import lombok.Setter;
@Getter @Setter @Entity @Table(name="mensajes_ocultos_usuario",uniqueConstraints=@UniqueConstraint(name="uk_oculto_mensaje_usuario",columnNames={"mensaje_id","usuario_id"}))
public class MensajeOculto {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="mensaje_id",nullable=false) private Mensaje mensaje;
 @Column(name="usuario_id",nullable=false) private Integer usuarioId;
 @Column(name="fecha_ocultamiento",nullable=false) private LocalDateTime fechaOcultamiento;
 @PrePersist void crear(){if(fechaOcultamiento==null)fechaOcultamiento=LocalDateTime.now();}
}
