package com.connectaoficios.api.dtos.busqueda;

import java.math.BigDecimal;

public record TrabajadorBusquedaSalida(Integer trabajadorId, String fotoPerfil, String oficio,
        Long categoriaId, String categoria, Double calificacion, long cantidadResenas,
        BigDecimal precioDesde, boolean disponible, boolean verificado, String departamento,
        String distrito, BigDecimal latitudAproximada, BigDecimal longitudAproximada,
        Double distanciaKm) {}
