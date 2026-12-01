package com.connectaoficios.api.controladores;

import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoAprobar;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoFiltroDTO;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoGuardar;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoSalida;
import com.connectaoficios.api.dtos.transaccionpago.IngresosSimulados;
import com.connectaoficios.api.dtos.transaccionpago.PagoSimuladoConfirmar;
import com.connectaoficios.api.enums.EstadoTransaccion;
import com.connectaoficios.api.enums.MetodoPagoSimulado;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.servicios.interfaces.ITransaccionPagoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/transacciones-pago")
public class TransaccionPagoController {


    private final ITransaccionPagoService transaccionPagoService;

    public TransaccionPagoController(
            ITransaccionPagoService transaccionPagoService
    ) {
        this.transaccionPagoService =
                transaccionPagoService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<TransaccionPagoSalida> guardar(
            @Valid @RequestBody TransaccionPagoGuardar dto,
            JwtAuthenticationToken authentication
    ) {
        Integer trabajadorId =
                obtenerIdDeUsuario(
                        authentication.getToken()
                );

        TransaccionPagoSalida transaccion =
                transaccionPagoService.guardar(
                        dto,
                        trabajadorId
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(transaccion);
    }

    @GetMapping
    @PreAuthorize(
            "hasAnyRole('ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')"
    )
    public ResponseEntity<Page<TransaccionPagoSalida>>
    obtenerTodosPaginados(
            Pageable pageable
    ) {
        return ResponseEntity.ok(
                transaccionPagoService
                        .obtenerTodosPaginados(
                                pageable
                        )
        );
    }

    @GetMapping("/paginadas")
    @PreAuthorize(
            "hasAnyRole('ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')"
    )
    public ResponseEntity<PaginaSalida<TransaccionPagoSalida>>
    buscarConFiltros(
            @RequestParam(required = false) Long promocionId,
            @RequestParam(required = false) Long servicioId,
            @RequestParam(required = false) Integer trabajadorId,
            @RequestParam(required = false) EstadoTransaccion estado,
            @RequestParam(required = false) MetodoPagoSimulado metodo,
            @RequestParam(required = false) String moneda,
            @RequestParam(required = false) String referenciaExterna,
            @RequestParam(required = false) BigDecimal montoMinimo,
            @RequestParam(required = false) BigDecimal montoMaximo,
            @RequestParam(required = false) LocalDateTime fechaDesde,
            @RequestParam(required = false) LocalDateTime fechaHasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        TransaccionPagoFiltroDTO filtro =
                new TransaccionPagoFiltroDTO();

        filtro.setPromocionId(promocionId);
        filtro.setServicioId(servicioId);
        filtro.setTrabajadorId(trabajadorId);
        filtro.setEstado(estado);
        filtro.setMetodo(metodo);
        filtro.setMoneda(moneda);
        filtro.setReferenciaExterna(referenciaExterna);
        filtro.setMontoMinimo(montoMinimo);
        filtro.setMontoMaximo(montoMaximo);
        filtro.setFechaDesde(fechaDesde);
        filtro.setFechaHasta(fechaHasta);

        return ResponseEntity.ok(
                transaccionPagoService
                        .buscarConFiltros(
                                filtro,
                                page,
                                size
                        )
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TRABAJADOR', 'ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')")
    public ResponseEntity<TransaccionPagoSalida> obtenerPorId(
            @PathVariable Long id, JwtAuthenticationToken authentication
    ) {
        var transaccion = transaccionPagoService.obtenerPorId(id);
        if (!esAdministrador(authentication) && !transaccion.getTrabajadorId().equals(obtenerIdDeUsuario(authentication.getToken()))) {
            throw new AccessDeniedException("Transacción no autorizada");
        }
        return ResponseEntity.ok(transaccion);
    }

    @GetMapping("/ingresos-simulados")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')")
    public IngresosSimulados ingresosSimulados() {
        return transaccionPagoService.ingresosSimulados();
    }

    @GetMapping("/estado/{estado}")
    @PreAuthorize(
            "hasAnyRole('ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')"
    )
    public ResponseEntity<Page<TransaccionPagoSalida>>
    obtenerPorEstado(
            @PathVariable EstadoTransaccion estado,
            Pageable pageable
    ) {
        return ResponseEntity.ok(
                transaccionPagoService
                        .obtenerPorEstado(
                                estado,
                                pageable
                        )
        );
    }

    @GetMapping("/promocion/{promocionId}")
    @PreAuthorize("hasAnyRole('TRABAJADOR', 'ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')")
    public ResponseEntity<List<TransaccionPagoSalida>>
    obtenerPorPromocion(
            @PathVariable Long promocionId, JwtAuthenticationToken authentication
    ) {
        var transacciones = transaccionPagoService.obtenerPorPromocion(promocionId);
        if (esAdministrador(authentication)) return ResponseEntity.ok(transacciones);
        var trabajadorId = obtenerIdDeUsuario(authentication.getToken());
        return ResponseEntity.ok(transacciones.stream().filter(t -> trabajadorId.equals(t.getTrabajadorId())).toList());
    }

    @GetMapping("/mis-transacciones")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<List<TransaccionPagoSalida>>
    obtenerMisTransacciones(
            JwtAuthenticationToken authentication
    ) {
        Integer trabajadorId =
                obtenerIdDeUsuario(
                        authentication.getToken()
                );

        return ResponseEntity.ok(
                transaccionPagoService
                        .obtenerPorTrabajador(
                                trabajadorId
                        )
        );
    }

    @PutMapping("/{id}/aprobar")
    @PreAuthorize(
            "hasAnyRole('ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')"
    )
    public ResponseEntity<TransaccionPagoSalida> aprobar(
            @PathVariable Long id,
            @Valid @RequestBody TransaccionPagoAprobar dto
    ) {
        return ResponseEntity.ok(
                transaccionPagoService
                        .aprobar(
                                id,
                                dto
                        )
        );
    }

    @PutMapping("/{id}/pago-simulado")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<TransaccionPagoSalida> procesarPagoSimulado(
            @PathVariable Long id,
            @Valid @RequestBody PagoSimuladoConfirmar confirmacion,
            JwtAuthenticationToken authentication
    ) {
        Integer trabajadorId =
                obtenerIdDeUsuario(
                        authentication.getToken()
                );

        return ResponseEntity.ok(
                transaccionPagoService
                        .procesarPagoSimulado(
                                id,
                                trabajadorId,
                                confirmacion
                        )
        );
    }

    @PutMapping("/{id}/rechazar")
    @PreAuthorize(
            "hasAnyRole('ADMINISTRADOR', 'ADMINISTRADORPRINCIPAL')"
    )
    public ResponseEntity<TransaccionPagoSalida> rechazar(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                transaccionPagoService
                        .rechazar(id)
        );
    }

    @PutMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('TRABAJADOR')")
    public ResponseEntity<TransaccionPagoSalida> cancelar(
            @PathVariable Long id,
            JwtAuthenticationToken authentication
    ) {
        Integer trabajadorId =
                obtenerIdDeUsuario(
                        authentication.getToken()
                );

        return ResponseEntity.ok(
                transaccionPagoService
                        .cancelar(
                                id,
                                trabajadorId
                        )
        );
    }

    private boolean esAdministrador(JwtAuthenticationToken authentication) {
        return authentication.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMINISTRADOR") || a.getAuthority().equals("ROLE_ADMINISTRADORPRINCIPAL"));
    }

    private Integer obtenerIdDeUsuario(Jwt jwt) {
        return com.connectaoficios.api.seguridad.IdentidadJwt.usuarioId(jwt);
    }
}
