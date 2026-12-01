package com.connectaoficios.api.dtos.mensaje;
import java.time.LocalDateTime;
public record RecursoChatSalida(Long id,Long mensajeId,String tipo,String nombreOriginal,String mimeType,Long tamanoBytes,String url,LocalDateTime fecha,Integer remitenteId) {}
