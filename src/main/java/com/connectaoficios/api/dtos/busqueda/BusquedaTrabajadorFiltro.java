package com.connectaoficios.api.dtos.busqueda;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter @Setter
public class BusquedaTrabajadorFiltro {
    private Long categoriaId;
    private String oficio, departamento, distrito;
    private BigDecimal calificacionMin, precioMin, precioMax;
    private Boolean disponible, verificado;
    private Double latitud, longitud, distanciaMaxKm;
    private String orden = "RELEVANCIA";
    private int pagina = 0, tamano = 20;
}
