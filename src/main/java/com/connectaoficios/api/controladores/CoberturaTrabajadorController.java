package com.connectaoficios.api.controladores;

import com.connectaoficios.api.seguridad.IdentidadJwt;
import com.connectaoficios.api.servicios.implementaciones.CoberturaTrabajadorService;
import com.connectaoficios.api.servicios.implementaciones.CoberturaTrabajadorService.*;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cobertura-trabajadores")
public class CoberturaTrabajadorController {

    private final CoberturaTrabajadorService cobertura;

    public CoberturaTrabajadorController(CoberturaTrabajadorService cobertura) {
        this.cobertura = cobertura;
    }

    @GetMapping("/mi-ubicacion")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<UbicacionPerfilSalida> obtener(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(cobertura.obtener(IdentidadJwt.usuarioId(jwt)));
    }

    @PutMapping("/mi-ubicacion")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<UbicacionPerfilSalida> guardar(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody UbicacionPerfilGuardar datos) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(cobertura.guardar(IdentidadJwt.usuarioId(jwt), datos));
    }

    @DeleteMapping("/mi-ubicacion")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<Void> eliminar(@AuthenticationPrincipal Jwt jwt) {
        cobertura.eliminar(IdentidadJwt.usuarioId(jwt));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/evaluar")
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<List<CoberturaServicio>> evaluar(@Valid @RequestBody ConsultaCobertura consulta) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(cobertura.evaluar(consulta));
    }

    @GetMapping("/mis-servicios")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<List<ServicioConCobertura>> listarServicios(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(cobertura.listarServicios(IdentidadJwt.usuarioId(jwt)));
    }

    @GetMapping("/mis-servicios/{servicioId}")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<CoberturaGeografica> obtenerServicio(@AuthenticationPrincipal Jwt jwt,
                                                              @PathVariable Long servicioId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(cobertura.obtenerServicio(IdentidadJwt.usuarioId(jwt), servicioId));
    }

    @PutMapping("/mis-servicios/{servicioId}")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<CoberturaGeografica> guardarServicio(@AuthenticationPrincipal Jwt jwt,
                                                              @PathVariable Long servicioId,
                                                              @Valid @RequestBody CoberturaGeografica datos) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(cobertura.guardarServicio(IdentidadJwt.usuarioId(jwt), servicioId, datos));
    }

    @DeleteMapping("/mis-servicios/{servicioId}")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<Void> eliminarServicio(@AuthenticationPrincipal Jwt jwt, @PathVariable Long servicioId) {
        cobertura.eliminarServicio(IdentidadJwt.usuarioId(jwt), servicioId);
        return ResponseEntity.noContent().build();
    }
}
