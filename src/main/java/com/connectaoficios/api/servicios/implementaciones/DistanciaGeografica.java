package com.connectaoficios.api.servicios.implementaciones;

import java.math.BigDecimal;

final class DistanciaGeografica {

    static final int BANDA_KM = 5;
    private static final double RADIO_TIERRA_KM = 6371.0088;

    private DistanciaGeografica() {
    }

    static double haversine(BigDecimal latitud, BigDecimal longitud,
                            BigDecimal latitudDestino, BigDecimal longitudDestino) {
        double latOrigen = Math.toRadians(latitud.doubleValue());
        double latDestino = Math.toRadians(latitudDestino.doubleValue());
        double diferenciaLongitud = Math.toRadians(longitudDestino.subtract(longitud).doubleValue());
        double termino = senoCuadrado(latDestino - latOrigen)
                + Math.cos(latOrigen) * Math.cos(latDestino) * senoCuadrado(diferenciaLongitud);
        return desdeTermino(termino);
    }

    static double desdeTermino(double termino) {
        return RADIO_TIERRA_KM * 2 * Math.asin(Math.sqrt(Math.min(1, termino)));
    }

    // El término de Haversine crece con la distancia hasta la antípoda.
    static double terminoMaximo(int distanciaKm) {
        return senoCuadrado(distanciaKm / RADIO_TIERRA_KM);
    }

    static int bandaSuperior(double distanciaKm) {
        return Math.max(BANDA_KM, (int) Math.ceil(distanciaKm / BANDA_KM) * BANDA_KM);
    }

    private static double senoCuadrado(double angulo) {
        return Math.pow(Math.sin(angulo / 2), 2);
    }
}
