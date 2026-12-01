package com.connectaoficios.api.dtos.servicio;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record MapaServiciosSalida(int totalServicios, List<Servicio> servicios) {
    public record Servicio(Long servicioId, Integer trabajadorId, String titulo, String fotoUrl,
                           BigDecimal tarifaMinima, BigDecimal calificacion, Integer distanciaKm,
                           Set<String> distritos) {}
}
