package com.connectaoficios.api.dtos.transaccionpago;

import com.connectaoficios.api.enums.EstadoTransaccion;
import com.connectaoficios.api.enums.MetodoPagoSimulado;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class TransaccionPagoSalida {

    private Long id;

    private Long promocionId;

    private Long servicioId;

    private Integer trabajadorId;

    private BigDecimal monto;

    private BigDecimal precioBase;
    private BigDecimal porcentajeComision;
    private BigDecimal importeComision;
    private MetodoPagoSimulado metodoSimulado;
    private Boolean simulada;
    private String servicioTitulo;
    private String planNombre;

    private String moneda;

    private String referenciaExterna;

    private EstadoTransaccion estado;

    private LocalDateTime fecha;
}
