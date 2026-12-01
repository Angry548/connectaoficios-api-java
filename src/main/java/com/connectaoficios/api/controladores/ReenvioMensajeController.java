package com.connectaoficios.api.controladores;
import com.connectaoficios.api.dtos.mensaje.MensajeSalida;
import com.connectaoficios.api.seguridad.IdentidadJwt;
import com.connectaoficios.api.servicios.implementaciones.ReenvioMensajeService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/mensajes") @PreAuthorize("hasAnyRole('CLIENTE','TRABAJADOR')")
public class ReenvioMensajeController {
 private final ReenvioMensajeService servicio;
 public ReenvioMensajeController(ReenvioMensajeService servicio){this.servicio=servicio;}
 public record Entrada(Long conversacionDestinoId) {}
 @PostMapping("/{mensajeId}/reenvios") @ResponseStatus(HttpStatus.CREATED)
 public MensajeSalida reenviar(@PathVariable Long mensajeId,@RequestBody Entrada entrada,@AuthenticationPrincipal Jwt jwt){return servicio.reenviar(mensajeId,entrada.conversacionDestinoId(),IdentidadJwt.usuarioId(jwt));}
}
