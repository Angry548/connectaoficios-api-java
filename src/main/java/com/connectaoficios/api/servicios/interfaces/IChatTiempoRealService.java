package com.connectaoficios.api.servicios.interfaces;

import com.connectaoficios.api.dtos.mensaje.MensajeSalida;

public interface IChatTiempoRealService {

    default void publicarReaccion(Long conversacionId, Long mensajeId, Integer usuarioId, String emojiCodigo) {}

    void publicarMensaje(
            MensajeSalida mensaje
    );
}