package com.connectaoficios.api.dtos.busqueda;

import java.math.BigDecimal;

public record MarcadorTrabajadorSalida(Integer trabajadorId, BigDecimal latitudAproximada,
        BigDecimal longitudAproximada, String oficio, Double calificacion, BigDecimal precioDesde,
        boolean disponible, boolean verificado, String fotoPerfil) {
    public static MarcadorTrabajadorSalida de(TrabajadorBusquedaSalida t) {
        return new MarcadorTrabajadorSalida(t.trabajadorId(), t.latitudAproximada(), t.longitudAproximada(),
                t.oficio(), t.calificacion(), t.precioDesde(), t.disponible(), t.verificado(), t.fotoPerfil());
    }
}
