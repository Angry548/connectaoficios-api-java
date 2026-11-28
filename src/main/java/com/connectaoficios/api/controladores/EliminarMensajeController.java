package com.connectaoficios.api.controladores;
import com.connectaoficios.api.seguridad.IdentidadJwt;
import com.connectaoficios.api.servicios.implementaciones.EliminarMensajeService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/mensajes") @PreAuthorize("hasAnyRole('CLIENTE','TRABAJADOR')")
public class EliminarMensajeController {
 private final EliminarMensajeService servicio;
 public EliminarMensajeController(EliminarMensajeService servicio){this.servicio=servicio;}
 @DeleteMapping("/{id}/para-todos") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void eliminar(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt){servicio.eliminarParaTodos(id,IdentidadJwt.usuarioId(jwt));}
}
