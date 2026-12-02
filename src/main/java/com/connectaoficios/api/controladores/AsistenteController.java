package com.connectaoficios.api.controladores;

import com.connectaoficios.api.dtos.asistente.ConsultaAsistente;
import com.connectaoficios.api.seguridad.IdentidadJwt;
import com.connectaoficios.api.servicios.implementaciones.AsistenteService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Validator;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/asistente")
public class AsistenteController {
    private static final int MAX_BYTES = ConsultaAsistente.Imagen.MAX_BASE64 + 24_000;
    private final AsistenteService asistente;
    private final ObjectMapper json;
    private final Validator validator;

    public AsistenteController(AsistenteService asistente, ObjectMapper json, Validator validator) {
        this.asistente = asistente;
        this.json = json;
        this.validator = validator;
    }

    @PostMapping(value = "/consulta", consumes = "application/json")
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<?> consultar(HttpServletRequest request, @AuthenticationPrincipal Jwt jwt) {
        Integer usuarioId = IdentidadJwt.usuarioId(jwt);
        if (usuarioId == null || usuarioId <= 0) return ResponseEntity.status(403).build();

        ConsultaAsistente consulta;
        try {
            if (request.getContentLengthLong() > MAX_BYTES) return error(413, "Consulta demasiado extensa.");
            byte[] cuerpo = request.getInputStream().readNBytes(MAX_BYTES + 1);
            if (cuerpo.length > MAX_BYTES) return error(413, "Consulta demasiado extensa.");
            consulta = json.readerFor(ConsultaAsistente.class)
                    .with(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                          com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readValue(cuerpo);
            if (consulta != null && consulta.imagen() == null && cuerpo.length > 24_000) {
                return error(413, "Consulta demasiado extensa.");
            }
        } catch (IOException ex) {
            return error(400, "La consulta no tiene el formato esperado.");
        }

        if (consulta == null || !validator.validate(consulta).isEmpty()
                || ((consulta.mensaje() == null || consulta.mensaje().isBlank())
                    && consulta.visual() == null && consulta.imagen() == null)) {
            return error(400, "Describe el problema o adjunta un reconocimiento válido.");
        }
        try {
            return ResponseEntity.ok(asistente.consultar(usuarioId, consulta));
        } catch (AsistenteService.Fallo ex) {
            return error(ex.estado(), ex.getMessage());
        }
    }

    private ResponseEntity<Map<String, String>> error(int estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje));
    }
}
