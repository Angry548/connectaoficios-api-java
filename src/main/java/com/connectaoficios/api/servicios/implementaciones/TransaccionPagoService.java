package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.dtos.transaccionpago.IngresosSimulados;
import com.connectaoficios.api.dtos.transaccionpago.PagoSimuladoConfirmar;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoAprobar;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoFiltroDTO;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoGuardar;
import com.connectaoficios.api.dtos.transaccionpago.TransaccionPagoSalida;
import com.connectaoficios.api.enums.EstadoPromocion;
import com.connectaoficios.api.enums.EstadoTransaccion;
import com.connectaoficios.api.excepciones.RecursoNoEncontradoException;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.modelos.Promocion;
import com.connectaoficios.api.modelos.ImportesPromocion;
import com.connectaoficios.api.modelos.TransaccionPago;
import com.connectaoficios.api.repositorios.IPromocionRepository;
import com.connectaoficios.api.repositorios.ITransaccionPagoRepository;
import com.connectaoficios.api.servicios.interfaces.IPromocionService;
import com.connectaoficios.api.servicios.interfaces.ITransaccionPagoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class TransaccionPagoService implements ITransaccionPagoService {

    private static final int TAMANIO_MAXIMO_PAGINA = 100;

    private static final List<EstadoTransaccion> ESTADOS_BLOQUEAN_NUEVA_TRANSACCION =
            List.of(
                    EstadoTransaccion.PENDIENTE,
                    EstadoTransaccion.APROBADA
            );

    private final ITransaccionPagoRepository transaccionPagoRepository;
    private final IPromocionRepository promocionRepository;
    private final IPromocionService promocionService;

    public TransaccionPagoService(
            ITransaccionPagoRepository transaccionPagoRepository,
            IPromocionRepository promocionRepository,
            IPromocionService promocionService
    ) {
        this.transaccionPagoRepository = transaccionPagoRepository;
        this.promocionRepository = promocionRepository;
        this.promocionService = promocionService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransaccionPagoSalida> obtenerTodos() {
        return transaccionPagoRepository
                .findAll()
                .stream()
                .map(this::convertirASalida)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransaccionPagoSalida> obtenerTodosPaginados(
            Pageable pageable
    ) {
        return transaccionPagoRepository
                .findAll(pageable)
                .map(this::convertirASalida);
    }

    @Override
    @Transactional(readOnly = true)
    public TransaccionPagoSalida obtenerPorId(
            Long id
    ) {
        return convertirASalida(
                buscarPorIdOLanzar(id)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransaccionPagoSalida> obtenerPorTrabajador(
            Integer trabajadorId
    ) {
        return transaccionPagoRepository
                .findByTrabajadorId(trabajadorId)
                .stream()
                .map(this::convertirASalida)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransaccionPagoSalida> obtenerPorPromocion(
            Long promocionId
    ) {
        return transaccionPagoRepository
                .findByPromocion_Id(promocionId)
                .stream()
                .map(this::convertirASalida)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransaccionPagoSalida> obtenerPorEstado(
            EstadoTransaccion estado,
            Pageable pageable
    ) {
        return transaccionPagoRepository
                .findByEstado(
                        estado,
                        pageable
                )
                .map(this::convertirASalida);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaSalida<TransaccionPagoSalida> buscarConFiltros(
            TransaccionPagoFiltroDTO filtro,
            int pagina,
            int tamanio
    ) {
        validarRangoMontos(
                filtro.getMontoMinimo(),
                filtro.getMontoMaximo()
        );

        validarRangoFechas(
                filtro.getFechaDesde(),
                filtro.getFechaHasta()
        );

        String moneda =
                normalizarTexto(
                        filtro.getMoneda()
                );

        if (moneda != null) {
            moneda =
                    moneda.toUpperCase(
                            Locale.ROOT
                    );
        }

        String referenciaExterna =
                normalizarTexto(
                        filtro.getReferenciaExterna()
                );

        Pageable pageable =
                crearPageable(
                        pagina,
                        tamanio
                );

        Page<TransaccionPagoSalida> resultado =
                transaccionPagoRepository
                        .buscarConFiltros(
                                filtro.getPromocionId(),
                                filtro.getServicioId(),
                                filtro.getTrabajadorId(),
                                filtro.getEstado(),
                                filtro.getMetodo(),
                                moneda,
                                referenciaExterna,
                                filtro.getMontoMinimo(),
                                filtro.getMontoMaximo(),
                                filtro.getFechaDesde(),
                                filtro.getFechaHasta(),
                                pageable
                        )
                        .map(this::convertirASalida);

        return PaginaSalida.desde(
                resultado
        );
    }

    @Override
    @Transactional
    public TransaccionPagoSalida guardar(TransaccionPagoGuardar dto, Integer trabajadorId) {
        Promocion promocion = bloquearPromocion(dto.getPromocionId());
        exigirPropietario(promocion, trabajadorId);

        boolean simulada = Boolean.TRUE.equals(dto.getSimulada());
        var existente = transaccionPagoRepository.findFirstByPromocion_IdAndEstadoInOrderByIdDesc(
                promocion.getId(), ESTADOS_BLOQUEAN_NUEVA_TRANSACCION);
        if (existente.isPresent()) {
            if (simulada && Boolean.TRUE.equals(existente.get().getSimulada())) {
                return convertirASalida(existente.get());
            }
            throw new ReglaNegocioException("Ya existe una transacción pendiente o aprobada para esta promoción");
        }
        if (promocion.getEstado() != EstadoPromocion.PENDIENTE) {
            throw new ReglaNegocioException("Solo se puede pagar una promoción pendiente");
        }

        var importes = promocion.getImportes();
        if (simulada && importes == null) {
            throw new ReglaNegocioException("La promoción anterior no conserva un importe acordado para la simulación");
        }
        if (!simulada && importes != null) {
            throw new ReglaNegocioException("Actualiza la aplicación para iniciar un pago simulado de esta promoción");
        }
        BigDecimal monto = simulada ? importes.getTotal() : promocion.getPlan().getPrecio();
        if (!simulada && (dto.getMonto() == null || dto.getMonto().compareTo(monto) != 0
                || dto.getMoneda() == null || dto.getMoneda().isBlank())) {
            throw new ReglaNegocioException("El monto y la moneda de la transacción anterior deben ser válidos");
        }

        TransaccionPago transaccion = new TransaccionPago();
        transaccion.setPromocion(promocion);
        transaccion.setTrabajadorId(trabajadorId);
        transaccion.setMonto(monto);
        transaccion.setMoneda(simulada ? "USD" : dto.getMoneda().trim().toUpperCase(Locale.ROOT));
        if (simulada) {
            transaccion.setSimulada(true);
            transaccion.setImportes(new ImportesPromocion(importes));
        }
        return convertirASalida(transaccionPagoRepository.save(transaccion));
    }

    @Override
    @Transactional
    public TransaccionPagoSalida aprobar(
            Long id,
            TransaccionPagoAprobar dto
    ) {
        TransaccionPago transaccion =
                bloquearTransaccion(id);

        if (Boolean.TRUE.equals(transaccion.getSimulada())) {
            throw new ReglaNegocioException("Utiliza el flujo de pago simulado para resolver este intento");
        }


        if (transaccion.getEstado()
                != EstadoTransaccion.PENDIENTE) {

            throw new ReglaNegocioException(
                    "Solo se puede aprobar una transacción en estado PENDIENTE"
            );
        }

        transaccion.setEstado(
                EstadoTransaccion.APROBADA
        );

        transaccion.setReferenciaExterna(
                dto.getReferenciaExterna().trim()
        );

        TransaccionPago actualizada =
                transaccionPagoRepository.save(
                        transaccion
                );

        promocionService.activar(
                transaccion
                        .getPromocion()
                        .getId()
        );

        return convertirASalida(
                actualizada
        );
    }

    @Override
    @Transactional
    public TransaccionPagoSalida procesarPagoSimulado(Long id, Integer trabajadorId, PagoSimuladoConfirmar confirmacion) {
        TransaccionPago transaccion = bloquearTransaccion(id);
        Promocion promocion = transaccion.getPromocion();
        exigirPropietario(promocion, trabajadorId);

        if (!Boolean.TRUE.equals(transaccion.getSimulada())) {
            throw new ReglaNegocioException("La transacción no fue creada como simulación");
        }
        if (transaccion.getEstado() == EstadoTransaccion.APROBADA
                || transaccion.getEstado() == EstadoTransaccion.RECHAZADA) {
            return convertirASalida(transaccion);
        }
        if (transaccion.getEstado() != EstadoTransaccion.PENDIENTE || promocion.getEstado() != EstadoPromocion.PENDIENTE) {
            throw new ReglaNegocioException("La promoción y el intento deben estar pendientes de pago");
        }

        transaccion.setMetodoSimulado(confirmacion.metodo());
        transaccion.setFecha(LocalDateTime.now());
        transaccion.setReferenciaExterna("SIM-" + UUID.randomUUID());
        if (Boolean.TRUE.equals(confirmacion.aprobado())) {
            transaccion.setEstado(EstadoTransaccion.APROBADA);
            promocionService.activar(promocion.getId());
        } else {
            transaccion.setEstado(EstadoTransaccion.RECHAZADA);
        }
        return convertirASalida(transaccion);
    }

    @Override
    @Transactional(readOnly = true)
    public IngresosSimulados ingresosSimulados() {
        var meses = transaccionPagoRepository.ingresosPorMes();
        var ahora = LocalDateTime.now();
        return new IngresosSimulados(
                meses.stream().map(IngresosSimulados.Periodo::ventas).reduce(BigDecimal.ZERO, BigDecimal::add),
                meses.stream().map(IngresosSimulados.Periodo::comisiones).reduce(BigDecimal.ZERO, BigDecimal::add),
                meses.stream().map(IngresosSimulados.Periodo::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                meses.stream().mapToLong(IngresosSimulados.Periodo::aprobadas).sum(),
                transaccionPagoRepository.countBySimuladaTrueAndEstado(EstadoTransaccion.PENDIENTE),
                promocionRepository.countByEstadoAndFechaInicioLessThanEqualAndFechaFinAfter(EstadoPromocion.ACTIVA, ahora, ahora),
                meses);
    }

    private Promocion bloquearPromocion(Long id) {
        return promocionRepository.bloquearPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la promoción"));
    }

    private TransaccionPago bloquearTransaccion(Long id) {
        Long promocionId = transaccionPagoRepository.obtenerPromocionId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la transacción"));
        bloquearPromocion(promocionId);
        return transaccionPagoRepository.bloquearPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la transacción"));
    }

    private void exigirPropietario(Promocion promocion, Integer trabajadorId) {
        if (!promocion.getTrabajadorId().equals(trabajadorId)) {
            throw new AccessDeniedException("La promoción no pertenece al trabajador autenticado");
        }
    }

    @Override
    @Transactional
    public TransaccionPagoSalida rechazar(
            Long id
    ) {
        TransaccionPago transaccion =
                bloquearTransaccion(id);

        if (Boolean.TRUE.equals(transaccion.getSimulada())) {
            throw new ReglaNegocioException("Utiliza el flujo de pago simulado para resolver este intento");
        }


        if (transaccion.getEstado()
                != EstadoTransaccion.PENDIENTE) {

            throw new ReglaNegocioException(
                    "Solo se puede rechazar una transacción en estado PENDIENTE"
            );
        }

        transaccion.setEstado(
                EstadoTransaccion.RECHAZADA
        );

        TransaccionPago actualizada =
                transaccionPagoRepository.save(
                        transaccion
                );

        promocionService.cancelar(
                transaccion
                        .getPromocion()
                        .getId()
        );

        return convertirASalida(
                actualizada
        );
    }

    @Override
    @Transactional
    public TransaccionPagoSalida cancelar(
            Long id,
            Integer trabajadorId
    ) {
        TransaccionPago transaccion =
                bloquearTransaccion(id);

        if (!transaccion
                .getTrabajadorId()
                .equals(trabajadorId)) {

            throw new ReglaNegocioException(
                    "La transacción no pertenece al trabajador autenticado"
            );
        }

        if (transaccion.getEstado()
                != EstadoTransaccion.PENDIENTE) {

            throw new ReglaNegocioException(
                    "Solo se puede cancelar una transacción en estado PENDIENTE"
            );
        }

        transaccion.setEstado(
                EstadoTransaccion.CANCELADA
        );

        TransaccionPago actualizada =
                transaccionPagoRepository.save(
                        transaccion
                );

        promocionService.cancelar(
                transaccion
                        .getPromocion()
                        .getId()
        );

        return convertirASalida(
                actualizada
        );
    }

    private Pageable crearPageable(
            int pagina,
            int tamanio
    ) {
        int paginaSegura =
                Math.max(
                        pagina,
                        0
                );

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
                        "fecha"
                )
        );
    }

    private void validarRangoMontos(
            BigDecimal montoMinimo,
            BigDecimal montoMaximo
    ) {
        if (montoMinimo != null
                && montoMinimo.compareTo(
                BigDecimal.ZERO
        ) < 0) {

            throw new ReglaNegocioException(
                    "El monto mínimo no puede ser negativo"
            );
        }

        if (montoMaximo != null
                && montoMaximo.compareTo(
                BigDecimal.ZERO
        ) < 0) {

            throw new ReglaNegocioException(
                    "El monto máximo no puede ser negativo"
            );
        }

        if (montoMinimo != null
                && montoMaximo != null
                && montoMinimo.compareTo(
                montoMaximo
        ) > 0) {

            throw new ReglaNegocioException(
                    "El monto mínimo no puede ser mayor que el monto máximo"
            );
        }
    }

    private void validarRangoFechas(
            LocalDateTime fechaDesde,
            LocalDateTime fechaHasta
    ) {
        if (fechaDesde != null
                && fechaHasta != null
                && fechaDesde.isAfter(fechaHasta)) {

            throw new ReglaNegocioException(
                    "La fecha inicial no puede ser posterior a la fecha final"
            );
        }
    }

    private String normalizarTexto(
            String texto
    ) {
        if (texto == null) {
            return null;
        }

        String valor =
                texto.trim();

        return valor.isEmpty()
                ? null
                : valor;
    }

    private TransaccionPago buscarPorIdOLanzar(
            Long id
    ) {
        return transaccionPagoRepository
                .findById(id)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "No se encontró la transacción con id "
                                        + id
                        )
                );
    }

    private TransaccionPagoSalida convertirASalida(
            TransaccionPago transaccion
    ) {
        TransaccionPagoSalida salida =
                new TransaccionPagoSalida();

        salida.setId(
                transaccion.getId()
        );

        salida.setPromocionId(
                transaccion
                        .getPromocion()
                        .getId()
        );

        salida.setServicioId(
                transaccion
                        .getPromocion()
                        .getServicio()
                        .getId()
        );

        salida.setTrabajadorId(
                transaccion.getTrabajadorId()
        );

        salida.setMonto(
                transaccion.getMonto()
        );

        salida.setMoneda(
                transaccion.getMoneda()
        );

        salida.setReferenciaExterna(
                transaccion.getReferenciaExterna()
        );

        salida.setEstado(
                transaccion.getEstado()
        );

        salida.setFecha(
                transaccion.getFecha()
        );

        salida.setPlanNombre(transaccion.getPromocion().getPlan().getNombre());
        salida.setServicioTitulo(transaccion.getPromocion().getServicio().getTitulo());
        salida.setSimulada(transaccion.getSimulada());
        salida.setMetodoSimulado(transaccion.getMetodoSimulado());
        var importes = transaccion.getImportes();
        if (importes != null) {
            salida.setPrecioBase(importes.getPrecioBase());
            salida.setPorcentajeComision(importes.getPorcentajeComision());
            salida.setImporteComision(importes.getImporteComision());
        }
        return salida;
    }
}
