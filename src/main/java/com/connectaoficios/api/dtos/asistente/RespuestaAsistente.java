package com.connectaoficios.api.dtos.asistente;

import java.math.BigDecimal;

public record RespuestaAsistente(
        String mensaje, Long categoriaId, String categoriaNombre, Intencion intencion,
        boolean requiereInformacion, boolean buscar, boolean requiereConfirmacion,
        ConsultaAsistente.Dia dia, BigDecimal tarifaMaxima, boolean economico, boolean posiblePeligro) {
    public enum Intencion { BUSCAR, AJUSTAR, MAS_RESULTADOS, ACLARAR, FUERA_DE_ALCANCE }
}
