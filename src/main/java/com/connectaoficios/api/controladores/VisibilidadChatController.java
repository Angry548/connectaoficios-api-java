package com.connectaoficios.api.controladores;
import com.connectaoficios.api.seguridad.IdentidadJwt;
import com.connectaoficios.api.servicios.implementaciones.VisibilidadChatService;
import org.springframework.http.HttpStatus;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.security.oauth2.jwt.Jwt;import org.springframework.web.bind.annotation.*;
@RestController @PreAuthorize("hasAnyRole('CLIENTE','TRABAJADOR')")
public class VisibilidadChatController {
 private final VisibilidadChatService servicio;
 public VisibilidadChatController(VisibilidadChatService servicio){this.servicio=servicio;}
 @DeleteMapping("/api/mensajes/{id}/para-mi") @ResponseStatus(HttpStatus.NO_CONTENT) public void ocultar(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt){servicio.ocultar(id,IdentidadJwt.usuarioId(jwt));}
 @DeleteMapping("/api/conversaciones/{id}/mensajes") @ResponseStatus(HttpStatus.NO_CONTENT) public void vaciar(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt){servicio.vaciar(id,IdentidadJwt.usuarioId(jwt));}
}
