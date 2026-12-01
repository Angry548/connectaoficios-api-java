package com.connectaoficios.api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum MetodoPagoSimulado {
    STRIPE_SIMULADO,
    TIGO_MONEY_SIMULADO;

    @JsonCreator
    public static MetodoPagoSimulado desdeJson(String valor) {
        return valueOf(valor);
    }
}
