package com.connectaoficios.api.controladores;
import com.connectaoficios.api.dtos.comun.PaginaSalida;import com.connectaoficios.api.dtos.mensaje.RecursoChatSalida;
import com.connectaoficios.api.seguridad.IdentidadJwt;import com.connectaoficios.api.servicios.implementaciones.RecursoChatService;
import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.security.oauth2.jwt.Jwt;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/conversaciones/{conversacionId}/recursos") @PreAuthorize("hasAnyRole('CLIENTE','TRABAJADOR')")
public class RecursoChatController {
 private final RecursoChatService servicio;public RecursoChatController(RecursoChatService servicio){this.servicio=servicio;}
 @GetMapping public PaginaSalida<RecursoChatSalida> consultar(@PathVariable Long conversacionId,@RequestParam(defaultValue="TODOS") String tipo,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@AuthenticationPrincipal Jwt jwt){return servicio.consultar(conversacionId,IdentidadJwt.usuarioId(jwt),tipo,page,size);}
}
