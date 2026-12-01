package com.connectaoficios.api.modelos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(
        name = "perfiles_trabajador",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_perfil_trabajador",
                        columnNames = "trabajador_id"
                )
        }
)
public class PerfilTrabajador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trabajador_id", nullable = false)
    private Integer trabajadorId;

    @Column(nullable = false)
    private Boolean verificado = false;

    @Column(name = "latitud_aproximada", precision = 9, scale = 6)
    private BigDecimal latitudAproximada;

    @Column(name = "longitud_aproximada", precision = 9, scale = 6)
    private BigDecimal longitudAproximada;

    @Column(name = "oficio_principal", length = 100)
    private String oficioPrincipal;

    @Column(name = "descripcion_profesional", length = 1000)
    private String descripcionProfesional;

    @Column(name = "experiencia_laboral", length = 2000)
    private String experienciaLaboral;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    @Column(name = "porcentaje_completitud", nullable = false)
    private Integer porcentajeCompletitud = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "zona_principal_id",
            foreignKey = @ForeignKey(name = "fk_perfil_zona_principal")
    )
    private ZonaCobertura zonaPrincipal;

    @JsonIgnore
    @Column(name = "latitud_base", precision = 9, scale = 6)
    private BigDecimal latitudBase;

    @JsonIgnore
    @Column(name = "longitud_base", precision = 9, scale = 6)
    private BigDecimal longitudBase;

    @JsonIgnore
    @Column(name = "radio_cobertura_km")
    private Integer radioCoberturaKm;

    @JsonIgnore
    @Column(name = "localidad_base", length = 180)
    private String localidadBase;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    public void prePersist() {
        validarUbicacionPublica();
        LocalDateTime ahora = LocalDateTime.now();

        fechaCreacion = ahora;
        fechaActualizacion = ahora;

        if (porcentajeCompletitud == null) {
            porcentajeCompletitud = 0;
        }
    }

    @PreUpdate
    public void preUpdate() {
        validarUbicacionPublica();
        fechaActualizacion = LocalDateTime.now();
    }

    private void validarUbicacionPublica() {
        if ((latitudAproximada == null) != (longitudAproximada == null)
                || (latitudAproximada != null && (latitudAproximada.abs().compareTo(BigDecimal.valueOf(90)) > 0
                || longitudAproximada.abs().compareTo(BigDecimal.valueOf(180)) > 0))) {
            throw new IllegalArgumentException("La ubicación pública requiere coordenadas válidas y completas");
        }
    }
}
