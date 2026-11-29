package com.connectaoficios.api.controladores;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;
import java.util.Date;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** HTTP + Spring Security + firma real + persistencia H2; no sustituye MySQL Docker. */
@SpringBootTest(properties = {"spring.profiles.active=local", "spring.datasource.url=jdbc:h2:mem:local_api;MODE=MySQL;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class LocalApiSecurityTest {
    @Autowired MockMvc mvc;
    @Value("${app.jwt.secret}") String secret;
    @Value("${app.jwt.issuer}") String issuer;
    @Value("${app.jwt.audience}") String audience;
    @Autowired com.connectaoficios.api.repositorios.IPerfilTrabajadorRepository perfiles;
    @Autowired com.connectaoficios.api.repositorios.ICategoriaRepository categorias;
    @Autowired com.connectaoficios.api.repositorios.IZonaCoberturaRepository zonas;
    @Autowired com.connectaoficios.api.repositorios.IPlanPromocionRepository planes;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.connectaoficios.api.repositorios.IConversacionRepository conversaciones;
    @Autowired com.connectaoficios.api.repositorios.ISolicitudServicioRepository solicitudes;

    String tokenRol(int id, String rol) throws Exception {
        var claims = new JWTClaimsSet.Builder().subject("" + id).issuer(issuer).audience(audience)
                .claim("role", rol).expirationTime(Date.from(Instant.now().plusSeconds(600))).build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(secret));
        return jwt.serialize();
    }

    org.springframework.test.web.servlet.ResultActions enviar(String metodo, String ruta, String token, String body) throws Exception {
        var request = request(org.springframework.http.HttpMethod.valueOf(metodo), ruta)
                .header("Authorization", "Bearer " + token);
        if (body != null) request.contentType("application/json").content(body);
        return mvc.perform(request);
    }

    long id(org.springframework.test.web.servlet.ResultActions result, String campo) throws Exception {
        Number value = com.jayway.jsonpath.JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$." + campo);
        return value.longValue();
    }

    @Test void flujoApiConPersistenciaYAutorizacion() throws Exception {
        // Perfiles de dominio con referencias ficticias externas, no cuentas de usuario Java.
        var perfil = new com.connectaoficios.api.modelos.PerfilTrabajador();
        perfil.setTrabajadorId(20010);
        perfil = perfiles.saveAndFlush(perfil);
        var categoria = new com.connectaoficios.api.modelos.Categoria();
        categoria.setNombre("LOCAL_HTTP_INTEGRATION");
        categoria = categorias.saveAndFlush(categoria);
        var zona = new com.connectaoficios.api.modelos.ZonaCobertura();
        zona.setDepartamento("Local"); zona.setMunicipio("Local");
        zona = zonas.saveAndFlush(zona);
        var plan = new com.connectaoficios.api.modelos.PlanPromocion();
        plan.setNombre("LOCAL_HTTP_PLAN"); plan.setDuracionDias(7); plan.setPrecio(new java.math.BigDecimal("10.00"));
        plan = planes.saveAndFlush(plan);
        String trabajador = tokenRol(20010, "Trabajador"), cliente = tokenRol(20020, "Cliente");
        String ajeno = tokenRol(20030, "Trabajador");
        String body = "{\"perfilTrabajadorId\":" + perfil.getId() + ",\"categoriaId\":" + categoria.getId()
                + ",\"titulo\":\"Servicio integración\",\"descripcion\":\"Local\",\"tarifaMinima\":10,\"zonasCoberturaIds\":[" + zona.getId() + "]}";
        enviar("POST", "/api/servicios", ajeno, body).andExpect(status().isForbidden());
        long servicio = id(enviar("POST", "/api/servicios", trabajador, body).andExpect(status().isCreated()), "id");
        enviar("GET", "/api/servicios/" + servicio, cliente, null).andExpect(status().isOk());
        long solicitud = id(enviar("POST", "/api/solicitudes", cliente,
                "{\"servicioId\":" + servicio + ",\"fechaPropuesta\":\"" + java.time.LocalDate.now().plusDays(1)
                        + "\",\"horaAproximada\":\"09:00:00\",\"direccionServicio\":\"Local\",\"descripcionTrabajo\":\"Local\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.clienteId").value(20020))
                .andExpect(jsonPath("$.trabajadorId").value(20010)), "idSolicitud");
        enviar("GET", "/api/solicitudes/" + solicitud, ajeno, null).andExpect(status().isForbidden());
        enviar("PATCH", "/api/solicitudes/" + solicitud + "/aceptar", ajeno, null).andExpect(status().isForbidden());
        enviar("PATCH", "/api/solicitudes/" + solicitud + "/aceptar", trabajador, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ACEPTADA"));
        long conversacion = id(enviar("POST", "/api/conversaciones", cliente, "{\"solicitudId\":" + solicitud + "}")
                .andExpect(status().isCreated()), "id");
        long mensaje = id(enviar("POST", "/api/mensajes", cliente, "{\"conversacionId\":" + conversacion + ",\"contenido\":\"Local\"}")
                .andExpect(status().isCreated()), "id");
        enviar("GET", "/api/mensajes/no-leidos/total", trabajador, null).andExpect(jsonPath("$.total").value(1));
        enviar("PUT", "/api/mensajes/" + mensaje + "/leido", trabajador, null).andExpect(status().isNoContent());
        enviar("GET", "/api/mensajes/no-leidos/total", trabajador, null).andExpect(jsonPath("$.total").value(0));
        enviar("PATCH", "/api/solicitudes/" + solicitud + "/iniciar", trabajador, null).andExpect(status().isOk());
        enviar("PATCH", "/api/solicitudes/" + solicitud + "/completar", trabajador, null).andExpect(status().isOk());
        enviar("POST", "/api/mensajes", cliente, "{\"conversacionId\":" + conversacion + ",\"contenido\":\"Despues de completar\"}")
                .andExpect(status().isCreated());
        enviar("POST", "/api/mensajes", trabajador, "{\"conversacionId\":" + conversacion + ",\"contenido\":\"Seguimos hablando\"}")
                .andExpect(status().isCreated());
        // El primer SELECT simula que un escritor externo creó el chat después
        // de la búsqueda. El INSERT real choca con el UNIQUE en H2.
        var consultasSimuladas = new java.util.concurrent.atomic.AtomicInteger();
        org.mockito.Mockito.doAnswer(invocacion -> consultasSimuladas.getAndIncrement() == 0
                ? java.util.Optional.empty() : conversaciones.findById(conversacion))
                .when(conversaciones).buscarConBloqueo(20020, 20010, servicio);
        long solicitud2 = id(enviar("POST", "/api/solicitudes", cliente,
                "{\"servicioId\":" + servicio + ",\"fechaPropuesta\":\"" + java.time.LocalDate.now().plusDays(2)
                        + "\",\"horaAproximada\":\"09:00:00\",\"direccionServicio\":\"Local\",\"descripcionTrabajo\":\"Otra vez\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.conversacionId").value(conversacion)), "idSolicitud");
        org.junit.jupiter.api.Assertions.assertEquals(conversacion,
                solicitudes.findById(solicitud2).orElseThrow().getConversacion().getId());
        org.junit.jupiter.api.Assertions.assertEquals(conversacion,
                solicitudes.findById(solicitud).orElseThrow().getConversacion().getId());
        org.junit.jupiter.api.Assertions.assertEquals(2, solicitudes.findByClienteId(20020).stream()
                .filter(s -> s.getServicio().getId().equals(servicio)).count());
        org.mockito.Mockito.verify(conversaciones, org.mockito.Mockito.atLeast(2))
                .buscarConBloqueo(20020, 20010, servicio);
        enviar("GET", "/api/conversaciones/solicitud/" + solicitud2, cliente, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(conversacion))
                .andExpect(jsonPath("$.servicioId").value(servicio))
                .andExpect(jsonPath("$.servicioTitulo").value("Servicio integración"));
        enviar("POST", "/api/conversaciones", trabajador, "{\"solicitudId\":" + solicitud2 + "}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(conversacion));
        enviar("GET", "/api/mensajes/conversacion/" + conversacion, cliente, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        enviar("GET", "/api/mensajes/conversacion/" + conversacion, ajeno, null)
                .andExpect(status().isBadRequest());
        enviar("PATCH", "/api/solicitudes/" + solicitud2 + "/rechazar", trabajador,
                "{\"motivoRechazo\":\"No disponible\"}").andExpect(status().isOk());
        enviar("POST", "/api/mensajes", cliente, "{\"conversacionId\":" + conversacion + ",\"contenido\":\"Tras rechazo\"}")
                .andExpect(status().isCreated());
        long solicitud3 = id(enviar("POST", "/api/solicitudes", cliente,
                "{\"servicioId\":" + servicio + ",\"fechaPropuesta\":\"" + java.time.LocalDate.now().plusDays(3)
                        + "\",\"horaAproximada\":\"09:00:00\",\"direccionServicio\":\"Local\",\"descripcionTrabajo\":\"Otra vez\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.conversacionId").value(conversacion)), "idSolicitud");
        enviar("PATCH", "/api/solicitudes/" + solicitud3 + "/cancelar", cliente,
                "{\"motivoCancelacion\":\"Cambio de planes\"}").andExpect(status().isOk());
        enviar("POST", "/api/mensajes", trabajador, "{\"conversacionId\":" + conversacion + ",\"contenido\":\"Tras cancelacion\"}")
                .andExpect(status().isCreated());
        long otroServicio = id(enviar("POST", "/api/servicios", trabajador,
                body.replace("Servicio integración", "Segundo servicio")).andExpect(status().isCreated()), "id");
        String contratarOtro = "{\"servicioId\":" + otroServicio + ",\"fechaPropuesta\":\""
                + java.time.LocalDate.now().plusDays(4)
                + "\",\"horaAproximada\":\"09:00:00\",\"direccionServicio\":\"Local\",\"descripcionTrabajo\":\"Concurrente\"}";
        var inicio = new java.util.concurrent.CountDownLatch(1);
        var ejecutor = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var primero = ejecutor.submit(() -> { inicio.await(); return id(enviar("POST", "/api/solicitudes", cliente, contratarOtro).andExpect(status().isCreated()), "conversacionId"); });
            var segundo = ejecutor.submit(() -> { inicio.await(); return id(enviar("POST", "/api/solicitudes", cliente, contratarOtro).andExpect(status().isCreated()), "conversacionId"); });
            inicio.countDown();
            long otroChat = primero.get(30, java.util.concurrent.TimeUnit.SECONDS);
            org.junit.jupiter.api.Assertions.assertEquals(otroChat, segundo.get(30, java.util.concurrent.TimeUnit.SECONDS));
            org.junit.jupiter.api.Assertions.assertNotEquals(conversacion, otroChat);
        } finally {
            ejecutor.shutdownNow();
        }
        enviar("POST", "/api/resenas", cliente, "{\"solicitudId\":" + solicitud + ",\"calificacion\":5}").andExpect(status().isCreated());
        enviar("GET", "/api/reputaciones/trabajador/" + perfil.getId(), cliente, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalResenas").value(1))
                .andExpect(jsonPath("$.serviciosCompletados").value(1));
        long promocion = id(enviar("POST", "/api/promociones", trabajador,
                "{\"servicioId\":" + servicio + ",\"planId\":" + plan.getId() + "}").andExpect(status().isCreated()), "id");
        long transaccion = id(enviar("POST", "/api/transacciones-pago", trabajador,
                "{\"promocionId\":" + promocion + ",\"monto\":10,\"moneda\":\"USD\"}").andExpect(status().isCreated()), "id");
        enviar("PUT", "/api/transacciones-pago/" + transaccion + "/pago-simulado", trabajador, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROBADA"));
        enviar("GET", "/api/promociones/" + promocion, trabajador, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ACTIVA"));
    }
    @Test void hu05CategoriasSeguridadYReactivacion() throws Exception {
        String principal = tokenRol(1, "AdministradorPrincipal"), admin = tokenRol(2, "Administrador");
        String ruta = "/api/categorias";
        String body = "{\"nombre\":\"HU05 electricidad\",\"descripcion\":\"Historico\"}";
        long registro = id(enviar("POST", ruta, principal, body).andExpect(status().isCreated()), "id");
        enviar("GET", ruta + "/todas", admin, null).andExpect(status().isOk());
        enviar("PUT", ruta + "/" + registro, principal, "{\"descripcion\":\"Editada\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.descripcion").value("Editada"));
        enviar("POST", ruta, admin, body).andExpect(status().isForbidden());
        enviar("PUT", ruta + "/" + registro, admin, body).andExpect(status().isForbidden());
        enviar("DELETE", ruta + "/" + registro, admin, null).andExpect(status().isForbidden());
        enviar("PATCH", ruta + "/" + registro + "/activar", admin, null).andExpect(status().isForbidden());
        enviar("DELETE", ruta + "/" + registro, principal, null).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertFalse(categorias.findById(registro).orElseThrow().getActivo());
        enviar("POST", ruta, principal, body).andExpect(status().isBadRequest());
        enviar("PATCH", ruta + "/" + registro + "/activar", principal, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(registro)).andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.descripcion").value("Editada"));
        enviar("PATCH", ruta + "/" + registro + "/activar", principal, null).andExpect(status().isOk());
        enviar("PATCH", ruta + "/999999999/activar", principal, null).andExpect(status().isNotFound());
    }

    @Test void hu05ZonasSeguridadYReactivacion() throws Exception {
        String principal = tokenRol(1, "AdministradorPrincipal"), admin = tokenRol(2, "Administrador");
        String ruta = "/api/zonas-cobertura";
        String body = "{\"departamento\":\"HU05\",\"municipio\":\"Municipio\",\"localidad\":\"Historico\"}";
        long registro = id(enviar("POST", ruta, principal, body).andExpect(status().isCreated()), "id");
        enviar("GET", ruta + "/todas", admin, null).andExpect(status().isOk());
        enviar("PUT", ruta + "/" + registro, principal, "{\"localidad\":\"Editada\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.localidad").value("Editada"));
        enviar("POST", ruta, admin, body).andExpect(status().isForbidden());
        enviar("PUT", ruta + "/" + registro, admin, body).andExpect(status().isForbidden());
        enviar("DELETE", ruta + "/" + registro, admin, null).andExpect(status().isForbidden());
        enviar("PATCH", ruta + "/" + registro + "/activar", admin, null).andExpect(status().isForbidden());
        enviar("DELETE", ruta + "/" + registro, principal, null).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertFalse(zonas.findById(registro).orElseThrow().getActivo());
        enviar("POST", ruta, principal, body).andExpect(status().isBadRequest());
        enviar("PATCH", ruta + "/" + registro + "/activar", principal, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(registro)).andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.localidad").value("Editada"));
        enviar("PATCH", ruta + "/" + registro + "/activar", principal, null).andExpect(status().isOk());
        enviar("PATCH", ruta + "/999999999/activar", principal, null).andExpect(status().isNotFound());
    }

    String token(String iss, String aud, long seconds, String key) throws Exception {
        var claims = new JWTClaimsSet.Builder().subject("42").issuer(iss).audience(aud)
                .claim("role", "Cliente").expirationTime(Date.from(Instant.now().plusSeconds(seconds))).build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(key));
        return jwt.serialize();
    }
    @Test void healthConsultaBaseLocal() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }
    @Test void openApiPublico() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andExpect(jsonPath("$.openapi").exists());
    }
    @Test void endpointProtegidoSinJwt() throws Exception {
        mvc.perform(get("/api/categorias")).andExpect(status().isUnauthorized());
    }
    @Test void jwtFirmadoPermiteConsulta() throws Exception {
        mvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token(issuer,audience,300,secret)))
                .andExpect(status().isOk());
    }
    @Test void firmaInvalida() throws Exception {
        mvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token(issuer,audience,300,"otra-clave-local-para-prueba-de-firma-de-64-caracteres-123456789")))
                .andExpect(status().isUnauthorized());
    }
    @Test void expirado() throws Exception {
        mvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token(issuer,audience,-300,secret)))
                .andExpect(status().isUnauthorized());
    }
    @Test void issuerInvalido() throws Exception {
        mvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token("otro",audience,300,secret)))
                .andExpect(status().isUnauthorized());
    }
    @Test void audienceInvalido() throws Exception {
        mvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token(issuer,"otro",300,secret)))
                .andExpect(status().isUnauthorized());
    }
    @Test void rolClienteNoEsAdmin() throws Exception {
        mvc.perform(get("/api/admin/estadisticas").header("Authorization", "Bearer " + token(issuer,audience,300,secret)))
                .andExpect(status().isForbidden());
    }
    @Test void corsLocalPermitido() throws Exception {
        mvc.perform(options("/api/categorias").header("Origin","http://localhost:5173").header("Access-Control-Request-Method","GET"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:5173"));
    }
    @Test void corsAjenoDenegado() throws Exception {
        mvc.perform(options("/api/categorias").header("Origin","https://example.invalid").header("Access-Control-Request-Method","GET"))
                .andExpect(status().isForbidden());
    }
}
