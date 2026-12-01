package com.connectaoficios.api.controladores;

import com.connectaoficios.api.dtos.busqueda.*;
import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.servicios.implementaciones.BusquedaTrabajadorService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trabajadores/busqueda-avanzada")
public class BusquedaTrabajadorController {
    private final BusquedaTrabajadorService servicio;
    public BusquedaTrabajadorController(BusquedaTrabajadorService servicio) { this.servicio = servicio; }
    @GetMapping
    public PaginaSalida<TrabajadorBusquedaSalida> buscar(@ModelAttribute BusquedaTrabajadorFiltro filtro) {
        return servicio.buscar(filtro, false);
    }
    @GetMapping("/mapa")
    public PaginaSalida<MarcadorTrabajadorSalida> mapa(@ModelAttribute BusquedaTrabajadorFiltro filtro) {
        PaginaSalida<TrabajadorBusquedaSalida> origen = servicio.buscar(filtro, true);
        PaginaSalida<MarcadorTrabajadorSalida> salida = new PaginaSalida<>();
        salida.setContenido(origen.getContenido().stream().map(MarcadorTrabajadorSalida::de).toList());
        salida.setPagina(origen.getPagina()); salida.setTamanio(origen.getTamanio()); salida.setTotalElementos(origen.getTotalElementos());
        salida.setTotalPaginas(origen.getTotalPaginas()); salida.setPrimera(origen.isPrimera()); salida.setUltima(origen.isUltima());
        salida.setTieneAnterior(origen.isTieneAnterior()); salida.setTieneSiguiente(origen.isTieneSiguiente());
        return salida;
    }
}
