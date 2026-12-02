package com.connectaoficios.api.dtos.transaccionpago;

import java.math.BigDecimal;
import java.util.List;

public record IngresosSimulados(
        BigDecimal ventas, BigDecimal comisiones, BigDecimal total, long aprobadas,
        long pendientes, long promocionesActivas, List<Periodo> periodos
) {
    public record Periodo(int anio, int mes, BigDecimal ventas, BigDecimal comisiones, BigDecimal total, long aprobadas) {}
}
