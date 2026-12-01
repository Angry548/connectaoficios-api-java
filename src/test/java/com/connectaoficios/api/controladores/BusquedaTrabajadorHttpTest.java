package com.connectaoficios.api.controladores;

import com.connectaoficios.api.modelos.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BusquedaTrabajadorHttpTest {
    private static final String URL = "/api/trabajadores/busqueda-avanzada";
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    long categoriaId;

    @BeforeEach void preparar() {
        Categoria c = new Categoria(); c.setNombre("HTTP HU06"); em.persist(c); categoriaId=c.getId();
        ZonaCobertura z = new ZonaCobertura(); z.setDepartamento("Sonsonate"); z.setMunicipio("Nahuizalco"); em.persist(z);
        for (int i=0; i<3; i++) {
            PerfilTrabajador p = new PerfilTrabajador(); p.setTrabajadorId(91000+i); p.setOficioPrincipal("Electricista"); p.setZonaPrincipal(z); p.setVerificado(i==0); p.setFotoUrl("https://example.test/foto");
            if (i<2) { p.setLatitudAproximada(BigDecimal.valueOf(13.7+i*0.1)); p.setLongitudAproximada(BigDecimal.valueOf(-89.7)); }
            em.persist(p);
            Servicio s = new Servicio(); s.setPerfilTrabajador(p); s.setCategoria(c); s.setTitulo("Servicio"); s.setDescripcion("Descripcion"); s.setTarifaMinima(BigDecimal.valueOf(10+i)); em.persist(s);
        }
        em.flush();
    }
    @Test void sinFiltrosYContratoPublico() throws Exception {
        String json=mvc.perform(get(URL).with(jwt())).andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].trabajadorId").value(91000))
                .andExpect(jsonPath("$.contenido[0].oficio").value("Electricista"))
                .andExpect(jsonPath("$.contenido[0].fotoPerfil").exists())
                .andExpect(jsonPath("$.contenido[0].categoriaId").exists())
                .andExpect(jsonPath("$.contenido[0].precioDesde").exists())
                .andExpect(jsonPath("$.contenido[0].latitudAproximada").exists())
                .andExpect(jsonPath("$.contenido[0].longitudAproximada").exists())
                .andReturn().getResponse().getContentAsString();
        assertThat(json.toLowerCase()).doesNotContain("domicilio", "direccion", "dirección", "email", "telefono", "teléfono", "latitudprivada", "longitudprivada");
        assertThat(json).doesNotContain("\"latitud\":", "\"longitud\":");
    }
    @Test void combinacionYMapa() throws Exception {
        var q=get(URL).with(jwt()).param("categoriaId",Long.toString(categoriaId)).param("oficio","electricista").param("departamento","SONSONATE").param("distrito","Nahuizalco").param("verificado","true").param("latitud","13.7").param("longitud","-89.7").param("distanciaMaxKm","5");
        mvc.perform(q).andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(1)).andExpect(jsonPath("$.contenido[0].trabajadorId").value(91000));
        String json=mvc.perform(get(URL+"/mapa").with(jwt()).param("categoriaId",Long.toString(categoriaId)).param("verificado","true").param("latitud","13.7").param("longitud","-89.7").param("distanciaMaxKm","5"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(1)).andExpect(jsonPath("$.contenido[0].trabajadorId").value(91000)).andExpect(jsonPath("$.contenido[0].latitudAproximada").value(13.7)).andReturn().getResponse().getContentAsString();
        assertThat(json.toLowerCase()).doesNotContain("domicilio", "direccion", "email", "telefono", "latitudprivada", "longitudprivada");
    }
    @Test void paginacionYOrdenDistancia() throws Exception {
        mvc.perform(get(URL).with(jwt()).param("categoriaId",Long.toString(categoriaId)).param("pagina","1").param("tamano","1").param("orden","DISTANCIA").param("latitud","13.7").param("longitud","-89.7"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(3)).andExpect(jsonPath("$.pagina").value(1)).andExpect(jsonPath("$.contenido[0].trabajadorId").value(91001));
        mvc.perform(get(URL+"/mapa").with(jwt()).param("categoriaId",Long.toString(categoriaId))).andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(2));
    }
    @ParameterizedTest
    @ValueSource(strings={"latitud=91&longitud=0", "latitud=-91&longitud=0", "latitud=0&longitud=181", "latitud=0&longitud=-181", "latitud=0&longitud=0&distanciaMaxKm=0", "latitud=0&longitud=0&distanciaMaxKm=-1", "distanciaMaxKm=10", "precioMin=20&precioMax=10", "calificacionMin=6", "calificacionMin=-1", "tamano=0", "tamano=101", "orden=INVALIDO"})
    void parametrosInvalidos(String query) throws Exception {
        mvc.perform(get(URL+"?"+query).with(jwt())).andExpect(status().isBadRequest()).andExpect(jsonPath("$.estado").value(400));
    }
    @Test void exigeAutenticacion() throws Exception { mvc.perform(get(URL)).andExpect(status().isUnauthorized()); }
}
