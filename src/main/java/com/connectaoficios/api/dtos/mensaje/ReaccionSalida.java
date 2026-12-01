package com.connectaoficios.api.dtos.mensaje;
import java.time.LocalDateTime;
public record ReaccionSalida(Integer usuarioId, String emojiCodigo, LocalDateTime fechaCreacion) {}
