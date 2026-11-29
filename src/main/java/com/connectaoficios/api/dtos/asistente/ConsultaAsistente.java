package com.connectaoficios.api.dtos.asistente;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record ConsultaAsistente(
        @Size(max = 600) String mensaje,
        @Valid Visual visual,
        @Size(max = 8) List<@NotNull @Valid Turno> historial,
        @Valid Preferencias preferencias) {

    public record Visual(@NotBlank @Size(max = 60) String etiqueta,
                         @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal confianza) {}
    public record Turno(@NotNull Rol rol, @NotBlank @Size(max = 600) String mensaje) {}
    public enum Rol { CLIENTE, ASISTENTE }
    public record Preferencias(@Positive Long categoriaId, Dia dia,
                              @DecimalMin("0") @DecimalMax("10000") BigDecimal tarifaMaxima,
                              boolean economico) {}
    public enum Dia { LUNES, MARTES, MIERCOLES, JUEVES, VIERNES, SABADO, DOMINGO }
}
