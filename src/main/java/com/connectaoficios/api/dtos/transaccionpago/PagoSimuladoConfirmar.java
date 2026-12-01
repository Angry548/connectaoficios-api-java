package com.connectaoficios.api.dtos.transaccionpago;

import com.connectaoficios.api.enums.MetodoPagoSimulado;
import jakarta.validation.constraints.NotNull;

public record PagoSimuladoConfirmar(
        @NotNull MetodoPagoSimulado metodo,
        @NotNull Boolean aprobado
) {}
