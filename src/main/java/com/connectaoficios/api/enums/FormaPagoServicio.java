package com.connectaoficios.api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum FormaPagoServicio {
    EFECTIVO,
    TRANSFERENCIA;

    @JsonCreator
    public static FormaPagoServicio desdeJson(String valor) {
        return valueOf(valor);
    }
}
