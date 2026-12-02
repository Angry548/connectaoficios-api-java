package com.connectaoficios.api.controladores;
import com.connectaoficios.api.dtos.mensaje.ReaccionSalida;
import com.connectaoficios.api.seguridad.IdentidadJwt;
import com.connectaoficios.api.servicios.implementaciones.ReaccionMensajeService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/mensajes/{mensajeId}/reacciones")
@PreAuthorize("hasAnyRole('CLIENTE','TRABAJADOR')")
public class ReaccionMensajeController {
 private final ReaccionMensajeService servicio;
 public ReaccionMensajeController(ReaccionMensajeService servicio){this.servicio=servicio;}
 public record Entrada(String emojiCodigo) {}
 @PutMapping public ReaccionSalida guardar(@PathVariable Long mensajeId,@RequestBody Entrada entrada,@AuthenticationPrincipal Jwt jwt){return servicio.guardar(mensajeId,IdentidadJwt.usuarioId(jwt),entrada.emojiCodigo());}
 @DeleteMapping @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void eliminar(@PathVariable Long mensajeId,@AuthenticationPrincipal Jwt jwt){servicio.eliminar(mensajeId,IdentidadJwt.usuarioId(jwt));}
 @GetMapping public List<ReaccionSalida> consultar(@PathVariable Long mensajeId,@AuthenticationPrincipal Jwt jwt){return servicio.consultar(mensajeId,IdentidadJwt.usuarioId(jwt));}
}
