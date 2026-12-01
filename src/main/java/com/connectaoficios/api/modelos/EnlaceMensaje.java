package com.connectaoficios.api.modelos;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;import lombok.Setter;
@Getter @Setter @Entity @Table(name="enlaces_mensaje",uniqueConstraints=@UniqueConstraint(name="uk_enlace_mensaje_hash",columnNames={"mensaje_id","url_hash"}))
public class EnlaceMensaje {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="mensaje_id",nullable=false) private Mensaje mensaje;
 @Column(nullable=false,length=2048) private String url;
 @Column(name="url_hash",nullable=false,length=64) private String urlHash;
 @Column(name="fecha_creacion",nullable=false) private LocalDateTime fechaCreacion;
 @PrePersist void crear(){if(fechaCreacion==null)fechaCreacion=LocalDateTime.now();}
}
