package com.connectaoficios.api.servicios.interfaces;

import com.connectaoficios.api.dtos.comun.PaginaSalida;
import com.connectaoficios.api.dtos.servicio.MapaServiciosSalida;
import com.connectaoficios.api.dtos.servicio.ServicioBusquedaSalida;
import com.connectaoficios.api.dtos.servicio.ServicioCambiarEstado;
import com.connectaoficios.api.dtos.servicio.ServicioFiltroDTO;
import com.connectaoficios.api.dtos.servicio.ServicioGuardar;
import com.connectaoficios.api.dtos.servicio.ServicioModificar;
import com.connectaoficios.api.dtos.servicio.ServicioSalida;

import java.util.List;

public interface IServicioService {

    ServicioSalida publicar(ServicioGuardar servicioGuardar);

    ServicioSalida modificar(
            Long id,
            ServicioModificar servicioModificar
    );

    ServicioSalida cambiarEstado(
            Long id,
            ServicioCambiarEstado servicioCambiarEstado
    );

    void eliminar(Long id);

    ServicioSalida obtenerPorId(Long id);

    List<ServicioSalida> listarActivos();

    List<ServicioSalida> listarPorCategoria(Long categoriaId);

    List<ServicioSalida> listarPorTrabajador(Long perfilTrabajadorId);

    List<ServicioSalida> buscarPorZona(Long zonaId);

    List<ServicioSalida> buscarConFiltros(ServicioFiltroDTO filtro);

    PaginaSalida<ServicioSalida> listarActivosPaginado(
            int pagina,
            int tamanio
    );

    PaginaSalida<ServicioSalida> listarPorCategoriaPaginado(
            Long categoriaId,
            int pagina,
            int tamanio
    );

    PaginaSalida<ServicioSalida> listarPorTrabajadorPaginado(
            Long perfilTrabajadorId,
            int pagina,
            int tamanio
    );

    PaginaSalida<ServicioSalida> buscarPorZonaPaginado(
            Long zonaId,
            int pagina,
            int tamanio
    );

    PaginaSalida<ServicioSalida> buscarConFiltrosPaginado(
            ServicioFiltroDTO filtro,
            int pagina,
            int tamanio
    );

    MapaServiciosSalida buscarParaMapa(ServicioFiltroDTO filtro);

    List<ServicioBusquedaSalida> buscarParaAutocomplete(
            String texto,
            int limite
    );
}
