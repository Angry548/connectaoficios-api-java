package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.enums.EstadoServicio;
import com.connectaoficios.api.excepciones.RecursoNoEncontradoException;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.modelos.PerfilTrabajador;
import com.connectaoficios.api.modelos.Servicio;
import com.connectaoficios.api.repositorios.IPerfilTrabajadorRepository;
import com.connectaoficios.api.repositorios.IReputacionTrabajadorRepository;
import com.connectaoficios.api.repositorios.IServicioRepository;
import com.connectaoficios.api.repositorios.IZonaCoberturaRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.HashMap;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class CoberturaTrabajadorService {

    private static final Pattern DATOS_PRIVADOS_LOCALIDAD = Pattern.compile(
            "(?iu)(?:[+-]?\\d{1,3}\\.\\d{2,}\\s*[,; ]\\s*[+-]?\\d{1,3}\\.\\d{2,})"
                    + "|(?:^|[,;]\\s*)(?:calle|avenida|pasaje|bulevar|boulevard|carretera|apartamento|lote)\\b"
                    + "|#\\s*\\d|https?://|@"
    );

    public record UbicacionBase(
            @NotNull @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 6) BigDecimal latitud,
            @NotNull @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6) BigDecimal longitud,
            @NotNull @Min(5) @Max(50) Integer radioKm) {}

    public record UbicacionPerfilGuardar(
            @NotNull @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 6) BigDecimal latitud,
            @NotNull @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6) BigDecimal longitud,
            @NotNull @Min(5) @Max(50) Integer radioKm,
            boolean sincronizarZonaPrincipal,
            @Positive Long zonaPrincipalId,
            @Size(max = 180) String localidad) {}

    public record UbicacionPerfilSalida(BigDecimal latitud, BigDecimal longitud, Integer radioKm, String localidad) {}

    public record ConsultaCobertura(
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud,
            @NotEmpty @Size(max = 200) Set<@NotNull @Positive Long> servicioIds,
            @NotNull @Size(max = 200) Set<@NotNull @Positive Long> zonaIds) {}

    public record CoberturaGeografica(@NotNull @Valid UbicacionBase ubicacion,
                                      @Size(max = 180) String localidad) {}

    public record ServicioConCobertura(Long servicioId, String titulo, CoberturaGeografica cobertura) {}

    public record CoberturaServicio(Long servicioId, boolean coberturaDirecta, boolean porRadio,
                                   boolean porZona, boolean alternativaCercana,
                                   Integer distanciaKm, String origenDistancia, ReputacionResumen reputacion) {}

    public record ReputacionResumen(BigDecimal promedioCalificacion, Integer totalResenas) {}

    private final IPerfilTrabajadorRepository perfiles;
    private final IServicioRepository servicios;
    private final IReputacionTrabajadorRepository reputaciones;
    private final IZonaCoberturaRepository zonas;

    public CoberturaTrabajadorService(IPerfilTrabajadorRepository perfiles, IServicioRepository servicios,
                                      IReputacionTrabajadorRepository reputaciones, IZonaCoberturaRepository zonas) {
        this.perfiles = perfiles;
        this.servicios = servicios;
        this.reputaciones = reputaciones;
        this.zonas = zonas;
    }

    @Transactional(readOnly = true)
    public UbicacionPerfilSalida obtener(Integer trabajadorId) {
        return ubicacion(perfil(trabajadorId));
    }

    @Transactional
    public UbicacionPerfilSalida guardar(Integer trabajadorId, UbicacionPerfilGuardar datos) {
        PerfilTrabajador perfil = perfil(trabajadorId);
        String localidad = datos.localidad() == null ? null : datos.localidad().trim();
        if (localidad != null && DATOS_PRIVADOS_LOCALIDAD.matcher(localidad).find()) {
            throw new ReglaNegocioException("Indica solo la localidad, sin direcciones ni coordenadas");
        }
        boolean mismoCentro = perfil.getLatitudBase() != null && perfil.getLongitudBase() != null
                && perfil.getLatitudBase().compareTo(datos.latitud()) == 0
                && perfil.getLongitudBase().compareTo(datos.longitud()) == 0;
        if (localidad != null || !mismoCentro) {
            perfil.setLocalidadBase(localidad == null || localidad.isEmpty() ? null : localidad);
        }
        if (datos.sincronizarZonaPrincipal()) {
            perfil.setZonaPrincipal(datos.zonaPrincipalId() == null ? null
                    : zonas.findById(datos.zonaPrincipalId())
                            .filter(zona -> Boolean.TRUE.equals(zona.getActivo()))
                            .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la zona principal activa")));
        }
        perfil.setLatitudBase(datos.latitud());
        perfil.setLongitudBase(datos.longitud());
        perfil.setRadioCoberturaKm(datos.radioKm());
        return ubicacion(perfil);
    }

    @Transactional
    public void eliminar(Integer trabajadorId) {
        PerfilTrabajador perfil = perfil(trabajadorId);
        perfil.setLatitudBase(null);
        perfil.setLongitudBase(null);
        perfil.setRadioCoberturaKm(null);
        perfil.setLocalidadBase(null);
    }

    @Transactional(readOnly = true)
    public CoberturaGeografica obtenerServicio(Integer trabajadorId, Long servicioId) {
        return cobertura(servicioPropio(trabajadorId, servicioId));
    }

    @Transactional(readOnly = true)
    public List<ServicioConCobertura> listarServicios(Integer trabajadorId) {
        return servicios.buscarCoberturasPropias(trabajadorId).stream()
                .map(s -> new ServicioConCobertura(s.getId(), s.getTitulo(), cobertura(s)))
                .toList();
    }

    @Transactional
    public CoberturaGeografica guardarServicio(Integer trabajadorId, Long servicioId, CoberturaGeografica datos) {
        Servicio servicio = servicioPropio(trabajadorId, servicioId);
        servicio.setLatitudCobertura(datos.ubicacion().latitud());
        servicio.setLongitudCobertura(datos.ubicacion().longitud());
        servicio.setRadioCoberturaKm(datos.ubicacion().radioKm());
        servicio.setLocalidadCobertura(datos.localidad() == null ? null : datos.localidad().trim());
        return cobertura(servicio);
    }

    @Transactional
    public void eliminarServicio(Integer trabajadorId, Long servicioId) {
        Servicio servicio = servicioPropio(trabajadorId, servicioId);
        servicio.setLatitudCobertura(null);
        servicio.setLongitudCobertura(null);
        servicio.setRadioCoberturaKm(null);
        servicio.setLocalidadCobertura(null);
    }

    private Servicio servicioPropio(Integer trabajadorId, Long servicioId) {
        return servicios.findByIdAndEliminadoFalse(servicioId)
                .filter(s -> trabajadorId.equals(s.getPerfilTrabajador().getTrabajadorId()))
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el servicio propio"));
    }

    private CoberturaGeografica cobertura(Servicio servicio) {
        UbicacionBase ubicacion = new UbicacionBase(servicio.getLatitudCobertura(),
                servicio.getLongitudCobertura(), servicio.getRadioCoberturaKm());
        return new CoberturaGeografica(ubicacion, servicio.getLocalidadCobertura());
    }

    @Transactional(readOnly = true)
    public List<CoberturaServicio> evaluar(ConsultaCobertura consulta) {
        List<Servicio> candidatos = servicios.buscarParaCobertura(consulta.servicioIds(), EstadoServicio.ACTIVO);
        if (candidatos.isEmpty()) return List.of();
        var ids = candidatos.stream().map(s -> s.getPerfilTrabajador().getId()).distinct().toList();
        var porPerfil = new HashMap<Long, ReputacionResumen>();
        for (var reputacion : reputaciones.findAllByPerfilTrabajadorIdIn(ids)) {
            porPerfil.put(reputacion.getPerfilTrabajador().getId(),
                    new ReputacionResumen(reputacion.getPromedioCalificacion(), reputacion.getTotalResenas()));
        }
        return candidatos.stream()
                .map(s -> evaluarServicio(s, consulta, porPerfil.get(s.getPerfilTrabajador().getId())))
                .toList();
    }

    private CoberturaServicio evaluarServicio(Servicio servicio, ConsultaCobertura consulta, ReputacionResumen reputacion) {
        UbicacionBase base = cobertura(servicio).ubicacion();
        boolean porZona = servicio.getZonasCobertura().stream()
                .anyMatch(zona -> Boolean.TRUE.equals(zona.getActivo()) && consulta.zonaIds().contains(zona.getId()));
        boolean tieneBase = base.latitud() != null && base.longitud() != null && base.radioKm() != null;
        double km = tieneBase ? haversine(consulta, base) : Double.POSITIVE_INFINITY;
        boolean porRadio = tieneBase && km <= base.radioKm();
        boolean directa = porRadio || porZona;
        // Entrega bandas de 5 km, sin coordenadas, rumbo ni distancia exacta.
        boolean cercana = !directa && km <= 50;
        Integer distancia = tieneBase && (directa || cercana) ? Math.max(5, (int) Math.ceil(km / 5) * 5) : null;
        return new CoberturaServicio(servicio.getId(), directa, porRadio, porZona, cercana,
                distancia, distancia != null ? "CENTRO_SERVICIO" : null, reputacion);
    }

    private double haversine(ConsultaCobertura consulta, UbicacionBase base) {
        double latCliente = Math.toRadians(consulta.latitud().doubleValue());
        double latBase = Math.toRadians(base.latitud().doubleValue());
        double diferenciaLongitud = Math.toRadians(base.longitud().subtract(consulta.longitud()).doubleValue());
        double a = Math.pow(Math.sin((latBase - latCliente) / 2), 2)
                + Math.cos(latCliente) * Math.cos(latBase) * Math.pow(Math.sin(diferenciaLongitud / 2), 2);
        return 6371.0088 * 2 * Math.asin(Math.sqrt(Math.min(1, a)));
    }

    private PerfilTrabajador perfil(Integer trabajadorId) {
        return perfiles.findByTrabajadorId(trabajadorId).orElseThrow(
                () -> new RecursoNoEncontradoException("No se encontró el perfil del trabajador"));
    }

    private UbicacionPerfilSalida ubicacion(PerfilTrabajador perfil) {
        return new UbicacionPerfilSalida(perfil.getLatitudBase(), perfil.getLongitudBase(),
                perfil.getRadioCoberturaKm(), perfil.getLocalidadBase());
    }
}
