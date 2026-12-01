package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.dtos.servicio.MapaServiciosSalida;
import com.connectaoficios.api.dtos.servicio.ServicioBusquedaSalida;
import com.connectaoficios.api.dtos.servicio.ServicioCambiarEstado;
import com.connectaoficios.api.dtos.servicio.ServicioFiltroDTO;
import com.connectaoficios.api.dtos.servicio.ServicioGuardar;
import com.connectaoficios.api.dtos.servicio.ServicioModificar;
import com.connectaoficios.api.dtos.servicio.ServicioSalida;
import com.connectaoficios.api.enums.EstadoServicio;
import com.connectaoficios.api.enums.FormaPagoServicio;
import com.connectaoficios.api.excepciones.RecursoNoEncontradoException;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.geografia.TerritorioSalvador;
import com.connectaoficios.api.modelos.Categoria;
import com.connectaoficios.api.modelos.PerfilTrabajador;
import com.connectaoficios.api.modelos.Servicio;
import com.connectaoficios.api.modelos.ZonaCobertura;
import com.connectaoficios.api.repositorios.ICategoriaRepository;
import com.connectaoficios.api.repositorios.IPerfilTrabajadorRepository;
import com.connectaoficios.api.repositorios.IServicioRepository;
import com.connectaoficios.api.repositorios.IZonaCoberturaRepository;
import com.connectaoficios.api.servicios.interfaces.IServicioService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ServicioService implements IServicioService {

    private static final int TAMANIO_MAXIMO_PAGINA = 100;
    private static final int LIMITE_MAXIMO_BUSQUEDA = 20;
    private static final Pattern DATOS_PRIVADOS_UBICACION = Pattern.compile(
            "(?iu)(?:[+-]?\\d{1,3}\\.\\d{2,}\\s*[,; ]\\s*[+-]?\\d{1,3}\\.\\d{2,})"
                    + "|(?:^|[,;]\\s*)(?:calle|avenida|pasaje|bulevar|boulevard|carretera|apartamento|lote)\\b"
                    + "|#\\s*\\d|https?://|@"
    );

    private final IServicioRepository servicioRepository;
    private final IPerfilTrabajadorRepository perfilTrabajadorRepository;
    private final ICategoriaRepository categoriaRepository;
    private final IZonaCoberturaRepository zonaCoberturaRepository;

    public ServicioService(
            IServicioRepository servicioRepository,
            IPerfilTrabajadorRepository perfilTrabajadorRepository,
            ICategoriaRepository categoriaRepository,
            IZonaCoberturaRepository zonaCoberturaRepository
    ) {
        this.servicioRepository = servicioRepository;
        this.perfilTrabajadorRepository = perfilTrabajadorRepository;
        this.categoriaRepository = categoriaRepository;
        this.zonaCoberturaRepository = zonaCoberturaRepository;
    }

    @Override
    @Transactional
    public ServicioSalida publicar(ServicioGuardar servicioGuardar) {

        PerfilTrabajador perfilTrabajador =
                buscarPerfilTrabajador(
                        servicioGuardar.getPerfilTrabajadorId()
                );

        Categoria categoria =
                buscarCategoriaActiva(
                        servicioGuardar.getCategoriaId()
                );

        validarTarifas(
                servicioGuardar.getTarifaMinima(),
                servicioGuardar.getTarifaMaxima()
        );

        Set<ZonaCobertura> zonasCobertura =
                buscarZonas(
                        servicioGuardar.getZonasCoberturaIds()
                );

        Servicio servicio = new Servicio();

        servicio.setPerfilTrabajador(perfilTrabajador);
        servicio.setCategoria(categoria);
        servicio.setTitulo(servicioGuardar.getTitulo().trim());
        servicio.setDescripcion(servicioGuardar.getDescripcion().trim());
        servicio.setTarifaMinima(servicioGuardar.getTarifaMinima());
        servicio.setTarifaMaxima(servicioGuardar.getTarifaMaxima());
        actualizarFormasPago(servicio, servicioGuardar.getFormasPagoAceptadas());
        servicio.setEstado(EstadoServicio.ACTIVO);
        servicio.setEliminado(false);
        servicio.setZonasCobertura(zonasCobertura);

        Servicio servicioPublicado =
                servicioRepository.save(servicio);

        return convertirASalida(servicioPublicado);
    }

    @Override
    @Transactional
    public ServicioSalida modificar(
            Long id,
            ServicioModificar servicioModificar
    ) {

        Servicio servicio = buscarServicio(id);

        if (servicioModificar.getCategoriaId() != null) {

            Categoria categoria =
                    buscarCategoriaActiva(
                            servicioModificar.getCategoriaId()
                    );

            servicio.setCategoria(categoria);
        }

        if (servicioModificar.getTitulo() != null) {

            String titulo =
                    servicioModificar.getTitulo().trim();

            if (titulo.isBlank()) {
                throw new ReglaNegocioException(
                        "El título del servicio no puede estar vacío"
                );
            }

            servicio.setTitulo(titulo);
        }

        if (servicioModificar.getDescripcion() != null) {

            String descripcion =
                    servicioModificar.getDescripcion().trim();

            if (descripcion.isBlank()) {
                throw new ReglaNegocioException(
                        "La descripción del servicio no puede estar vacía"
                );
            }

            servicio.setDescripcion(descripcion);
        }

        BigDecimal tarifaMinima =
                servicioModificar.getTarifaMinima() != null
                        ? servicioModificar.getTarifaMinima()
                        : servicio.getTarifaMinima();

        BigDecimal tarifaMaxima =
                servicioModificar.getTarifaMaxima() != null
                        ? servicioModificar.getTarifaMaxima()
                        : servicio.getTarifaMaxima();

        validarTarifas(tarifaMinima, tarifaMaxima);

        if (servicioModificar.getTarifaMinima() != null) {
            servicio.setTarifaMinima(
                    servicioModificar.getTarifaMinima()
            );
        }

        if (servicioModificar.getTarifaMaxima() != null) {
            servicio.setTarifaMaxima(
                    servicioModificar.getTarifaMaxima()
            );
        }

        if (servicioModificar.getFormasPagoAceptadas() != null) {
            actualizarFormasPago(servicio, servicioModificar.getFormasPagoAceptadas());
        }

        if (servicioModificar.getZonasCoberturaIds() != null) {

            Set<ZonaCobertura> zonasCobertura =
                    buscarZonas(
                            servicioModificar.getZonasCoberturaIds()
                    );

            servicio.setZonasCobertura(zonasCobertura);
        }

        Servicio servicioActualizado =
                servicioRepository.save(servicio);

        return convertirASalida(servicioActualizado);
    }

    @Override
    @Transactional
    public ServicioSalida cambiarEstado(
            Long id,
            ServicioCambiarEstado servicioCambiarEstado
    ) {

        Servicio servicio = buscarServicio(id);

        servicio.setEstado(
                servicioCambiarEstado.getEstado()
        );

        Servicio servicioActualizado =
                servicioRepository.save(servicio);

        return convertirASalida(servicioActualizado);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {

        Servicio servicio = buscarServicio(id);

        servicio.setEliminado(true);

        servicioRepository.save(servicio);
    }

    @Override
    @Transactional(readOnly = true)
    public ServicioSalida obtenerPorId(Long id) {

        return convertirASalida(
                buscarServicio(id)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioSalida> listarActivos() {

        return convertirLista(
                servicioRepository
                        .findAllByEliminadoFalseAndEstadoOrderByFechaCreacionDesc(
                                EstadoServicio.ACTIVO
                        )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioSalida> listarPorCategoria(
            Long categoriaId
    ) {

        return convertirLista(
                servicioRepository
                        .findAllByCategoriaIdAndEliminadoFalseOrderByFechaCreacionDesc(
                                categoriaId
                        )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioSalida> listarPorTrabajador(
            Long perfilTrabajadorId
    ) {

        return convertirLista(
                servicioRepository
                        .findAllByPerfilTrabajadorIdAndEliminadoFalseOrderByFechaCreacionDesc(
                                perfilTrabajadorId
                        )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioSalida> buscarPorZona(Long zonaId) {

        return convertirLista(
                servicioRepository
                        .findAllByZonaCoberturaId(zonaId)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioSalida> buscarConFiltros(
            ServicioFiltroDTO filtro
    ) {

        return convertirLista(
                servicioRepository.buscarConFiltros(
                        filtro.getCategoriaId(),
                        filtro.getZonaId(),
                        filtro.getDiaSemana(),
                        filtro.getTarifaMinima(),
                        filtro.getTarifaMaxima()
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaSalida<ServicioSalida> listarActivosPaginado(
            int pagina,
            int tamanio
    ) {

        Pageable pageable =
                crearPageable(pagina, tamanio);

        Page<ServicioSalida> resultado =
                servicioRepository
                        .findAllByEliminadoFalseAndEstado(
                                EstadoServicio.ACTIVO,
                                pageable
                        )
                        .map(this::convertirASalida);

        return PaginaSalida.desde(resultado);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaSalida<ServicioSalida> listarPorCategoriaPaginado(
            Long categoriaId,
            int pagina,
            int tamanio
    ) {

        Pageable pageable =
                crearPageable(pagina, tamanio);

        Page<ServicioSalida> resultado =
                servicioRepository
                        .findAllByCategoriaIdAndEliminadoFalse(
                                categoriaId,
                                pageable
                        )
                        .map(this::convertirASalida);

        return PaginaSalida.desde(resultado);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaSalida<ServicioSalida> listarPorTrabajadorPaginado(
            Long perfilTrabajadorId,
            int pagina,
            int tamanio
    ) {

        Pageable pageable =
                crearPageable(pagina, tamanio);

        Page<ServicioSalida> resultado =
                servicioRepository
                        .findAllByPerfilTrabajadorIdAndEliminadoFalse(
                                perfilTrabajadorId,
                                pageable
                        )
                        .map(this::convertirASalida);

        return PaginaSalida.desde(resultado);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaSalida<ServicioSalida> buscarPorZonaPaginado(
            Long zonaId,
            int pagina,
            int tamanio
    ) {

        Pageable pageable =
                crearPageable(pagina, tamanio);

        Page<ServicioSalida> resultado =
                servicioRepository
                        .findAllByZonaCoberturaId(
                                zonaId,
                                pageable
                        )
                        .map(this::convertirASalida);

        return PaginaSalida.desde(resultado);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaSalida<ServicioSalida> buscarConFiltrosPaginado(
            ServicioFiltroDTO filtro,
            int pagina,
            int tamanio
    ) {

        PageRequest paginaSolicitada =
                crearPageable(pagina, tamanio);
        Pageable pageable = paginaSolicitada.withSort(
                paginaSolicitada.getSort().and(Sort.by(Sort.Direction.DESC, "id")));
        var busqueda = prepararBusqueda(filtro);

        Page<ServicioSalida> resultado =
                servicioRepository
                        .buscarConFiltrosPaginado(busqueda, pageable)
                        .map(servicio -> {
                            ServicioSalida salida = convertirASalida(servicio);
                            if (busqueda.terminoDistanciaMaxima() != null) {
                                double km = DistanciaGeografica.haversine(filtro.getLatitud(), filtro.getLongitud(),
                                        servicio.getLatitudCobertura(), servicio.getLongitudCobertura());
                                salida.setDistanciaKm(Math.min(filtro.getDistanciaMaximaKm(),
                                        DistanciaGeografica.bandaSuperior(km)));
                            }
                            return salida;
                        });

        return PaginaSalida.desde(resultado);
    }

    @Override
    @Transactional(readOnly = true)
    public MapaServiciosSalida buscarParaMapa(ServicioFiltroDTO filtro) {
        var busqueda = prepararBusqueda(filtro);
        Set<Long> zonas = new HashSet<>(busqueda.zonasTerritoriales());
        Set<Long> centros = new HashSet<>(busqueda.centrosTerritoriales());
        Map<Long, MapaServiciosSalida.Servicio> resultados = new LinkedHashMap<>();
        for (var fila : servicioRepository.buscarParaMapa(busqueda)) {
            var servicio = resultados.computeIfAbsent(fila.getServicioId(), id -> {
                Integer distancia = fila.getTerminoDistancia() == null ? null
                        : Math.min(filtro.getDistanciaMaximaKm(), DistanciaGeografica.bandaSuperior(
                                DistanciaGeografica.desdeTermino(fila.getTerminoDistancia())));
                var salida = new MapaServiciosSalida.Servicio(id, fila.getTrabajadorId(), fila.getTitulo(), fila.getFotoUrl(),
                        fila.getTarifaMinima(), fila.getCalificacion(), distancia, new LinkedHashSet<>());
                if (busqueda.zonaId() == null && (!busqueda.filtroTerritorial() || centros.contains(id))) {
                    agregarDistrito(salida, TerritorioSalvador.resolverCentro(fila.getLocalidadCentro()));
                }
                return salida;
            });
            if (fila.getZonaId() != null && (!busqueda.filtroTerritorial() || zonas.contains(fila.getZonaId()))) {
                agregarDistrito(servicio, TerritorioSalvador.resolverZona(
                        fila.getDepartamentoZona(), fila.getMunicipioZona(), fila.getLocalidadZona()));
            }
        }
        return new MapaServiciosSalida(resultados.size(),
                resultados.values().stream().filter(servicio -> !servicio.distritos().isEmpty()).toList());
    }

    private static void agregarDistrito(MapaServiciosSalida.Servicio servicio, TerritorioSalvador.Referencia referencia) {
        if (referencia != null && referencia.codigoDistrito() != null) {
            servicio.distritos().add(referencia.codigoDistrito());
        }
    }

    private IServicioRepository.Busqueda prepararBusqueda(ServicioFiltroDTO filtro) {
        validarRangoTarifasFiltro(filtro);
        BigDecimal calificacionMinima = filtro.getCalificacionMinima();
        if (calificacionMinima != null && (calificacionMinima.signum() < 0
                || calificacionMinima.compareTo(BigDecimal.valueOf(5)) > 0)) {
            throw new ReglaNegocioException("La calificación mínima debe estar entre 0 y 5");
        }
        Double terminoDistanciaMaxima = validarDistanciaFiltro(filtro);
        FiltroTerritorial territorio = resolverFiltroTerritorial(filtro);
        return new IServicioRepository.Busqueda(normalizarTexto(filtro.getTexto()), filtro.getPerfilTrabajadorId(),
                filtro.getCategoriaId(), filtro.getZonaId(), territorio.activo(), idsParaConsulta(territorio.zonas()),
                idsParaConsulta(territorio.centros()), calificacionMinima, filtro.getLatitud(), filtro.getLongitud(),
                terminoDistanciaMaxima, filtro.getDiaSemana(), filtro.getEstado(),
                filtro.getTarifaMinima(), filtro.getTarifaMaxima());
    }

    private record FiltroTerritorial(boolean activo, List<Long> zonas, List<Long> centros) {}

    private FiltroTerritorial resolverFiltroTerritorial(ServicioFiltroDTO filtro) {
        String departamentoSolicitado = normalizarTexto(filtro.getDepartamento());
        String distrito = normalizarTexto(filtro.getDistrito());
        if (departamentoSolicitado == null && distrito == null) {
            return new FiltroTerritorial(false, List.of(), List.of());
        }
        var departamento = TerritorioSalvador.departamento(departamentoSolicitado);
        String codigoDepartamento = departamento != null ? departamento.codigo() : null;
        boolean departamentoLegado = departamentoSolicitado != null && departamento == null;
        List<Long> zonas = zonaCoberturaRepository.findAllByActivoTrueOrderByDepartamentoAscMunicipioAsc().stream()
                .filter(zona -> filtro.getZonaId() == null || filtro.getZonaId().equals(zona.getId()))
                .filter(zona -> departamentoLegado
                        ? distrito == null && TerritorioSalvador.mismaEtiqueta(departamentoSolicitado, zona.getDepartamento())
                        : coincideTerritorio(TerritorioSalvador.resolverZona(
                                zona.getDepartamento(), zona.getMunicipio(), zona.getLocalidad()),
                                codigoDepartamento, distrito))
                .map(ZonaCobertura::getId).toList();
        // Un centro aporta referencia territorial, pero carece de una relación con una zona adicional concreta.
        List<Long> centros = departamentoLegado || filtro.getZonaId() != null ? List.of()
                : servicioRepository.buscarReferenciasTerritoriales(
                        filtro.getEstado(), filtro.getCategoriaId(), filtro.getPerfilTrabajadorId()).stream()
                        .filter(centro -> coincideTerritorio(TerritorioSalvador.resolverCentro(centro.getLocalidad()),
                                codigoDepartamento, distrito))
                        .map(IServicioRepository.CentroTerritorial::getId).toList();
        return new FiltroTerritorial(true, zonas, centros);
    }

    private static boolean coincideTerritorio(TerritorioSalvador.Referencia referencia, String departamento, String distrito) {
        return referencia != null && (departamento == null || departamento.equals(referencia.codigoDepartamento()))
                && (distrito == null || distrito.equals(referencia.codigoDistrito()));
    }

    private static List<Long> idsParaConsulta(List<Long> ids) {
        return ids.isEmpty() ? List.of(0L) : ids;
    }

    private Double validarDistanciaFiltro(ServicioFiltroDTO filtro) {
        var latitud = filtro.getLatitud();
        var longitud = filtro.getLongitud();
        var limite = filtro.getDistanciaMaximaKm();
        if (latitud == null && longitud == null && limite == null) {
            return null;
        }
        if (latitud == null || longitud == null || limite == null
                || latitud.abs().compareTo(BigDecimal.valueOf(90)) > 0
                || longitud.abs().compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new ReglaNegocioException("Selecciona una ubicación válida y una distancia máxima");
        }
        if (limite < 5 || limite > 50 || limite % DistanciaGeografica.BANDA_KM != 0) {
            throw new ReglaNegocioException("La distancia máxima debe ser de 5 a 50 km en pasos de 5 km");
        }
        return DistanciaGeografica.terminoMaximo(limite);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioBusquedaSalida> buscarParaAutocomplete(
            String texto,
            int limite
    ) {

        String textoNormalizado =
                normalizarTexto(texto);

        if (textoNormalizado == null
                || textoNormalizado.length() < 2) {

            throw new ReglaNegocioException(
                    "Debe ingresar al menos 2 caracteres para buscar"
            );
        }

        int limiteSeguro =
                Math.max(
                        1,
                        Math.min(
                                limite,
                                LIMITE_MAXIMO_BUSQUEDA
                        )
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        limiteSeguro
                );

        List<Servicio> servicios =
                servicioRepository.buscarParaAutocomplete(
                        textoNormalizado,
                        EstadoServicio.ACTIVO,
                        pageable
                );

        List<ServicioBusquedaSalida> salida =
                new ArrayList<>();

        for (Servicio servicio : servicios) {

            salida.add(
                    convertirABusquedaSalida(servicio)
            );
        }

        return salida;
    }

    private void actualizarFormasPago(Servicio servicio, Set<FormaPagoServicio> formas) {
        if (formas == null || formas.isEmpty()) {
            throw new ReglaNegocioException("Selecciona al menos una forma de pago");
        }
        servicio.setAceptaEfectivo(formas.contains(FormaPagoServicio.EFECTIVO));
        servicio.setAceptaTransferencia(formas.contains(FormaPagoServicio.TRANSFERENCIA));
    }

    private PageRequest crearPageable(
            int pagina,
            int tamanio
    ) {

        int paginaSegura =
                Math.max(pagina, 0);

        int tamanioSeguro =
                Math.max(
                        1,
                        Math.min(
                                tamanio,
                                TAMANIO_MAXIMO_PAGINA
                        )
                );

        return PageRequest.of(
                paginaSegura,
                tamanioSeguro,
                Sort.by(
                        Sort.Direction.DESC,
                        "fechaCreacion"
                )
        );
    }

    private String normalizarTexto(String texto) {

        if (texto == null) {
            return null;
        }

        String textoLimpio =
                texto.trim();

        return textoLimpio.isBlank()
                ? null
                : textoLimpio;
    }

    private void validarRangoTarifasFiltro(
            ServicioFiltroDTO filtro
    ) {

        if (filtro.getTarifaMinima() != null
                && filtro.getTarifaMinima()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new ReglaNegocioException(
                    "La tarifa mínima no puede ser negativa"
            );
        }

        if (filtro.getTarifaMaxima() != null
                && filtro.getTarifaMaxima()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new ReglaNegocioException(
                    "La tarifa máxima no puede ser negativa"
            );
        }

        if (filtro.getTarifaMinima() != null
                && filtro.getTarifaMaxima() != null
                && filtro.getTarifaMinima()
                .compareTo(filtro.getTarifaMaxima()) > 0) {

            throw new ReglaNegocioException(
                    "La tarifa mínima no puede ser mayor que la tarifa máxima"
            );
        }
    }

    private Servicio buscarServicio(Long id) {

        return servicioRepository
                .findByIdAndEliminadoFalse(id)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "No se encontró el servicio"
                        )
                );
    }

    private PerfilTrabajador buscarPerfilTrabajador(Long id) {

        return perfilTrabajadorRepository
                .findById(id)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "No se encontró el perfil del trabajador"
                        )
                );
    }

    private Categoria buscarCategoriaActiva(Long id) {

        Categoria categoria =
                categoriaRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new RecursoNoEncontradoException(
                                        "No se encontró la categoría"
                                )
                        );

        if (!Boolean.TRUE.equals(
                categoria.getActivo()
        )) {

            throw new ReglaNegocioException(
                    "La categoría no está activa"
            );
        }

        return categoria;
    }

    private void validarTarifas(
            BigDecimal tarifaMinima,
            BigDecimal tarifaMaxima
    ) {

        if (tarifaMaxima != null
                && tarifaMinima.compareTo(
                tarifaMaxima
        ) > 0) {

            throw new ReglaNegocioException(
                    "La tarifa mínima no puede ser mayor "
                            + "que la tarifa máxima"
            );
        }
    }

    private Set<ZonaCobertura> buscarZonas(
            Set<Long> zonasCoberturaIds
    ) {

        if (zonasCoberturaIds == null
                || zonasCoberturaIds.isEmpty()) {

            return new HashSet<>();
        }

        List<ZonaCobertura> zonasEncontradas =
                zonaCoberturaRepository
                        .findAllById(
                                zonasCoberturaIds
                        );

        if (zonasEncontradas.size()
                != zonasCoberturaIds.size()) {

            throw new RecursoNoEncontradoException(
                    "No se encontraron todas las zonas de cobertura "
                            + "seleccionadas"
            );
        }

        return new HashSet<>(
                zonasEncontradas
        );
    }

    private ServicioSalida convertirASalida(
            Servicio servicio
    ) {

        ServicioSalida salida =
                new ServicioSalida();

        salida.setId(servicio.getId());
        salida.setFormasPagoAceptadas(servicio.formasPagoAceptadas());

        salida.setPerfilTrabajadorId(
                servicio
                        .getPerfilTrabajador()
                        .getId()
        );

        salida.setCategoriaId(
                servicio
                        .getCategoria()
                        .getId()
        );

        salida.setTitulo(
                servicio.getTitulo()
        );

        salida.setDescripcion(
                servicio.getDescripcion()
        );

        salida.setTarifaMinima(
                servicio.getTarifaMinima()
        );

        salida.setTarifaMaxima(
                servicio.getTarifaMaxima()
        );

        salida.setEstado(
                servicio.getEstado()
        );

        salida.setFechaCreacion(
                servicio.getFechaCreacion()
        );

        salida.setFechaActualizacion(
                servicio.getFechaActualizacion()
        );

        Set<Long> zonasIds =
                new java.util.LinkedHashSet<>();

        for (ZonaCobertura zona :
                servicio.getZonasCobertura()) {

            zonasIds.add(
                    zona.getId()
            );
        }

        salida.setZonasCoberturaIds(
                zonasIds
        );

        if (servicio.getRadioCoberturaKm() != null) {
            salida.setRadioCoberturaKm(servicio.getRadioCoberturaKm());
            String localidad = servicio.getLocalidadCobertura();
            if (localidad != null && !localidad.isBlank()
                    && !DATOS_PRIVADOS_UBICACION.matcher(localidad.trim()).find()) {
                salida.setLocalidadCobertura(localidad.trim());
            }
        }

        return salida;
    }

    private ServicioBusquedaSalida convertirABusquedaSalida(
            Servicio servicio
    ) {

        return new ServicioBusquedaSalida(
                servicio.getId(),
                servicio.getTitulo(),
                servicio.getCategoria().getId(),
                servicio.getPerfilTrabajador().getId(),
                servicio.getTarifaMinima(),
                servicio.getTarifaMaxima()
        );
    }

    private List<ServicioSalida> convertirLista(
            List<Servicio> servicios
    ) {

        List<ServicioSalida> lista =
                new ArrayList<>();

        for (Servicio servicio : servicios) {

            lista.add(
                    convertirASalida(servicio)
            );
        }

        return lista;
    }
}
