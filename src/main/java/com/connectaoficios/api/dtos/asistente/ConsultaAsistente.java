package com.connectaoficios.api.dtos.asistente;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ConsultaAsistente(
        @Size(max = 600) String mensaje,
        @Valid Visual visual,
        @Size(max = 8) List<@NotNull @Valid Turno> historial,
        @Valid Preferencias preferencias,
        @Valid Imagen imagen) {

    public record Visual(@NotBlank @Size(max = 60) String etiqueta,
                         @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal confianza,
                         @Size(max = 5) Map<@Pattern(regexp = "Plomeria|Electricidad|Albanileria|Carpinteria|NoReconocido") String,
                                 @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal> probabilidades) {}
    public record Imagen(@NotNull @Pattern(regexp = "image/jpeg") String mimeType,
                         @NotBlank @Size(max = MAX_BASE64) String datos) {
        public static final int MAX_BASE64 = 4_000_000;
    }
    public record Turno(@NotNull Rol rol, @NotBlank @Size(max = 600) String mensaje) {}
    public enum Rol { CLIENTE, ASISTENTE }
    public record Preferencias(@Positive Long categoriaId, Dia dia,
                              @DecimalMin("0") @DecimalMax("10000") BigDecimal tarifaMaxima,
                              boolean economico) {}
    public enum Dia { LUNES, MARTES, MIERCOLES, JUEVES, VIERNES, SABADO, DOMINGO }
}
