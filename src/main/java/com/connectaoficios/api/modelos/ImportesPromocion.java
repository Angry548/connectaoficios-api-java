package com.connectaoficios.api.modelos;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
@Embeddable
public class ImportesPromocion {
    @Column(name = "precio_base", precision = 10, scale = 2, updatable = false)
    private BigDecimal precioBase;

    @Column(name = "porcentaje_comision", precision = 5, scale = 2, updatable = false)
    private BigDecimal porcentajeComision;

    @Column(name = "importe_comision", precision = 10, scale = 2, updatable = false)
    private BigDecimal importeComision;

    protected ImportesPromocion() {}

    public ImportesPromocion(BigDecimal precioBase, BigDecimal porcentajeComision) {
        this.precioBase = precioBase.setScale(2, RoundingMode.HALF_UP);
        this.porcentajeComision = porcentajeComision.setScale(2, RoundingMode.HALF_UP);
        this.importeComision = this.precioBase.multiply(this.porcentajeComision)
                .movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }

    public ImportesPromocion(ImportesPromocion acordados) {
        this.precioBase = acordados.precioBase;
        this.porcentajeComision = acordados.porcentajeComision;
        this.importeComision = acordados.importeComision;
    }

    public BigDecimal getTotal() {
        return precioBase.add(importeComision);
    }
}
