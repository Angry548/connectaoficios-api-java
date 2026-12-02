package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.busqueda.*;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.enums.DiaSemana;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class BusquedaTrabajadorServiceTest {
    @Autowired EntityManager em;
    @Autowired BusquedaTrabajadorService servicio;
    Long categoria;
    @BeforeEach void datos() {
        Categoria c = new Categoria(); c.setNombre("Electricidad HU06"); em.persist(c); categoria=c.getId();
        ZonaCobertura z = new ZonaCobertura(); z.setDepartamento("Sonsonate"); z.setMunicipio("Nahuizalco"); em.persist(z);
        for (int i=1; i<=3; i++) {
            PerfilTrabajador p = new PerfilTrabajador(); p.setTrabajadorId(90000+i); p.setOficioPrincipal(i==3?"Pintor":"Electricista"); p.setZonaPrincipal(z); p.setVerificado(i==1);
            if (i<3) { p.setLatitudAproximada(BigDecimal.valueOf(13.7 + (i-1)*0.1)); p.setLongitudAproximada(BigDecimal.valueOf(-89.7)); }
            em.persist(p);
            Servicio s = new Servicio(); s.setPerfilTrabajador(p); s.setCategoria(c); s.setTitulo("Servicio"); s.setDescripcion("Descripcion"); s.setTarifaMinima(BigDecimal.valueOf(i*10)); em.persist(s);
            if (i==1) {
                Servicio extra = new Servicio(); extra.setPerfilTrabajador(p); extra.setCategoria(c); extra.setTitulo("Otro"); extra.setDescripcion("Descripcion"); extra.setTarifaMinima(BigDecimal.valueOf(15)); em.persist(extra);
                DisponibilidadServicio d = new DisponibilidadServicio(); d.setServicio(s); d.setDiaSemana(DiaSemana.LUNES); d.setHoraInicio(LocalTime.of(8,0)); d.setHoraFin(LocalTime.of(10,0)); em.persist(d);
                SolicitudServicio solicitud = new SolicitudServicio(); solicitud.setServicio(s); solicitud.setClienteId(100); solicitud.setTrabajadorId(p.getTrabajadorId()); solicitud.setFechaPropuesta(LocalDate.now()); solicitud.setHoraAproximada(LocalTime.NOON); solicitud.setDireccion("privada"); solicitud.setDescripcionTrabajo("trabajo"); em.persist(solicitud);
                Resena r = new Resena(); r.setSolicitud(solicitud); r.setServicio(s); r.setPerfilTrabajador(p); r.setClienteId(100); r.setCalificacion(5); em.persist(r);
            }
        }
        em.flush();
    }
    @Test void filtraCombinaYNoDuplica() {
        BusquedaTrabajadorFiltro f = new BusquedaTrabajadorFiltro(); f.setCategoriaId(categoria); f.setOficio(" ELECTRICISTA "); f.setDepartamento("sonsonate"); f.setDistrito("NAHUIZALCO"); f.setVerificado(true); f.setDisponible(true); f.setCalificacionMin(BigDecimal.valueOf(4)); f.setPrecioMin(BigDecimal.valueOf(10)); f.setPrecioMax(BigDecimal.valueOf(15));
        var p=servicio.buscar(f,false); assertThat(p.getTotalElementos()).isEqualTo(1); var t=p.getContenido().getFirst(); assertThat(t.trabajadorId()).isEqualTo(90001); assertThat(t.cantidadResenas()).isEqualTo(1); assertThat(t.calificacion()).isEqualTo(5); assertThat(t.precioDesde()).isEqualByComparingTo("10");
    }
    @Test void distanciaMapaYNull() {
        BusquedaTrabajadorFiltro f=new BusquedaTrabajadorFiltro(); f.setCategoriaId(categoria); f.setLatitud(13.7); f.setLongitud(-89.7); f.setOrden("DISTANCIA");
        var lista=servicio.buscar(f,false); assertThat(lista.getTotalElementos()).isEqualTo(3); assertThat(lista.getContenido().getFirst().distanciaKm()).isCloseTo(0, within(0.01)); assertThat(lista.getContenido().get(1).distanciaKm()).isCloseTo(11.12,within(0.1)); assertThat(lista.getContenido().getLast().distanciaKm()).isNull();
        assertThat(servicio.buscar(f,true).getTotalElementos()).isEqualTo(2); f.setDistanciaMaxKm(5.0); assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(1); assertThat(servicio.buscar(f,true).getTotalElementos()).isEqualTo(1);
    }
    @Test void paginaDespuesDeFiltrarYOrdenar() {
        BusquedaTrabajadorFiltro f=new BusquedaTrabajadorFiltro(); f.setCategoriaId(categoria); f.setOrden("PRECIO_DESC"); f.setTamano(1); f.setPagina(1);
        var p=servicio.buscar(f,false); assertThat(p.getTotalElementos()).isEqualTo(3); assertThat(p.getContenido().getFirst().trabajadorId()).isEqualTo(90002);
    }
    @Test void validaEntrada() {
        BusquedaTrabajadorFiltro f=new BusquedaTrabajadorFiltro(); f.setDistanciaMaxKm(10.0); assertThatThrownBy(()->servicio.buscar(f,false)).isInstanceOf(ReglaNegocioException.class);
        f.setLatitud(91.0); f.setLongitud(0.0); assertThatThrownBy(()->servicio.buscar(f,false)).isInstanceOf(ReglaNegocioException.class);
        f.setLatitud(0.0); f.setLongitud(181.0); assertThatThrownBy(()->servicio.buscar(f,false)).isInstanceOf(ReglaNegocioException.class);
    }
    @Test void dtoNoContieneDatosPrivados() {
        assertThat(java.util.Arrays.stream(TrabajadorBusquedaSalida.class.getRecordComponents()).map(java.lang.reflect.RecordComponent::getName)).doesNotContain("direccion", "domicilio", "telefono", "email", "latitud", "longitud");
    }
    @Test void filtrosIndependientesYResenasAusentes() {
        BusquedaTrabajadorFiltro f=new BusquedaTrabajadorFiltro(); f.setCategoriaId(categoria);
        assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(3);
        f.setOficio("pintor"); assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(1);
        f.setOficio(null); f.setDepartamento("otra"); assertThat(servicio.buscar(f,false).getTotalElementos()).isZero();
        f.setDepartamento("sonsonate"); f.setDistrito("otro"); assertThat(servicio.buscar(f,false).getTotalElementos()).isZero();
        f.setDistrito("nahuizalco"); f.setCalificacionMin(BigDecimal.valueOf(4)); assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(1);
        f.setCalificacionMin(null); f.setDisponible(false); assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(2);
        assertThat(servicio.buscar(f,false).getContenido()).allSatisfy(t -> { assertThat(t.calificacion()).isNull(); assertThat(t.cantidadResenas()).isZero(); });
        f.setDisponible(null); f.setVerificado(false); assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(2);
    }
    @Test void preciosMinimoMaximoYRango() {
        BusquedaTrabajadorFiltro f=new BusquedaTrabajadorFiltro(); f.setCategoriaId(categoria); f.setPrecioMin(BigDecimal.valueOf(20));
        assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(2);
        f.setPrecioMin(null); f.setPrecioMax(BigDecimal.valueOf(15)); assertThat(servicio.buscar(f,false).getTotalElementos()).isEqualTo(1);
        f.setPrecioMin(BigDecimal.valueOf(15)); assertThat(servicio.buscar(f,false).getContenido().getFirst().precioDesde()).isEqualByComparingTo("15");
    }
}
