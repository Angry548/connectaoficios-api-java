package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.mensaje.MensajeGuardar;
import com.connectaoficios.api.dtos.mensaje.MensajeSalida;
import com.connectaoficios.api.enums.EstadoSolicitud;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.modelos.Conversacion;
import com.connectaoficios.api.modelos.Mensaje;
import com.connectaoficios.api.modelos.SolicitudServicio;
import com.connectaoficios.api.repositorios.IConversacionRepository;
import com.connectaoficios.api.repositorios.IMensajeRepository;
import com.connectaoficios.api.servicios.interfaces.IChatTiempoRealService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MensajeServiceTest {

    @Mock
    private IMensajeRepository mensajeRepository;

    @Mock
    private IConversacionRepository conversacionRepository;

    @Mock
    private IChatTiempoRealService chatTiempoRealService;

    private MensajeService mensajeService;

    private SolicitudServicio solicitud;
    private Conversacion conversacion;

    @BeforeEach
    void setUp() {

        mensajeService =
                new MensajeService(
                        mensajeRepository,
                        conversacionRepository,
                        chatTiempoRealService
                );

        lenient().when(mensajeRepository.contarVisible(anyLong(), anyInt())).thenReturn(1L);
        solicitud = new SolicitudServicio();
        solicitud.setId(1L);
        solicitud.setClienteId(10);
        solicitud.setTrabajadorId(20);
        solicitud.setEstado(
                EstadoSolicitud.ACEPTADA
        );

        conversacion = new Conversacion();
        conversacion.setId(1L);
        conversacion.setSolicitud(solicitud);
        lenient().when(conversacionRepository.bloquearPorId(1L)).thenReturn(Optional.of(conversacion));
    }

    @Test
    void guardar_debeGuardarYPublicarMensaje() {

        MensajeGuardar dto =
                new MensajeGuardar();

        dto.setConversacionId(1L);
        dto.setContenido("Hola, ¿cómo está?");

        when(
                conversacionRepository.findById(1L)
        ).thenReturn(Optional.of(conversacion));

        when(
                mensajeRepository.save(any(Mensaje.class))
        ).thenAnswer(invocation -> {

            Mensaje mensaje =
                    invocation.getArgument(0);

            mensaje.setId(1L);

            return mensaje;
        });

        MensajeSalida resultado =
                mensajeService.guardar(
                        dto,
                        10
                );

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals(1L, resultado.getConversacionId());
        assertEquals(10, resultado.getRemitenteId());
        assertEquals(
                "Hola, ¿cómo está?",
                resultado.getContenido()
        );
        assertFalse(resultado.getLeido());

        verify(
                mensajeRepository,
                times(1)
        ).save(any(Mensaje.class));

        verify(
                chatTiempoRealService,
                times(1)
        ).publicarMensaje(any(MensajeSalida.class));
    }

    @Test
    void guardar_debeRechazarUsuarioNoParticipante() {

        MensajeGuardar dto =
                new MensajeGuardar();

        dto.setConversacionId(1L);
        dto.setContenido("Mensaje");

        when(
                conversacionRepository.findById(1L)
        ).thenReturn(Optional.of(conversacion));

        assertThrows(
                ReglaNegocioException.class,
                () -> mensajeService.guardar(
                        dto,
                        99
                )
        );

        verify(
                mensajeRepository,
                never()
        ).save(any());

        verifyNoInteractions(
                chatTiempoRealService
        );
    }

    @Test
    void guardar_debePermitirEnvioCuandoSolicitudCompletada() {

        solicitud.setEstado(
                EstadoSolicitud.COMPLETADA
        );

        MensajeGuardar dto =
                new MensajeGuardar();

        dto.setConversacionId(1L);
        dto.setContenido("Mensaje");

        when(
                conversacionRepository.findById(1L)
        ).thenReturn(Optional.of(conversacion));

        when(mensajeRepository.save(any(Mensaje.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MensajeSalida resultado = mensajeService.guardar(dto, 10);

        assertEquals("Mensaje", resultado.getContenido());
        verify(mensajeRepository).save(any(Mensaje.class));
        verify(chatTiempoRealService).publicarMensaje(any(MensajeSalida.class));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(EstadoSolicitud.class)
    void guardar_permiteTodosLosEstadosParaParticipantes(EstadoSolicitud estado) {
        solicitud.setEstado(estado);
        MensajeGuardar dto = new MensajeGuardar();
        dto.setConversacionId(1L);
        dto.setContenido("Mensaje");
        when(conversacionRepository.findById(1L)).thenReturn(Optional.of(conversacion));
        when(mensajeRepository.save(any(Mensaje.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("Mensaje", mensajeService.guardar(dto, 20).getContenido());
        verify(chatTiempoRealService).publicarMensaje(any(MensajeSalida.class));
    }

    @Test
    void obtenerPorConversacion_debeRetornarHistorialCronologico() {

        Mensaje mensajeUno =
                crearMensaje(
                        1L,
                        10,
                        "Primer mensaje"
                );

        Mensaje mensajeDos =
                crearMensaje(
                        2L,
                        20,
                        "Segundo mensaje"
                );

        when(
                conversacionRepository.findById(1L)
        ).thenReturn(Optional.of(conversacion));

        when(
                mensajeRepository
                        .visibles(1L, 10)
        ).thenReturn(
                List.of(
                        mensajeUno,
                        mensajeDos
                )
        );

        List<MensajeSalida> resultado =
                mensajeService.obtenerPorConversacion(
                        1L,
                        10
                );

        assertEquals(2, resultado.size());

        assertEquals(
                "Primer mensaje",
                resultado.get(0).getContenido()
        );

        assertEquals(
                "Segundo mensaje",
                resultado.get(1).getContenido()
        );
    }

    @Test
    void obtenerPorConversacion_debePermitirHistorialCuandoEstaCompletada() {

        solicitud.setEstado(
                EstadoSolicitud.COMPLETADA
        );

        when(
                conversacionRepository.findById(1L)
        ).thenReturn(Optional.of(conversacion));

        when(
                mensajeRepository
                        .visibles(1L, 10)
        ).thenReturn(List.of());

        List<MensajeSalida> resultado =
                mensajeService.obtenerPorConversacion(
                        1L,
                        10
                );

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    void marcarComoLeido_debeMarcarMensajeRecibido() {

        Mensaje mensaje =
                crearMensaje(
                        1L,
                        20,
                        "Mensaje del trabajador"
                );

        when(
                mensajeRepository.findById(1L)
        ).thenReturn(Optional.of(mensaje));

        when(
                mensajeRepository.save(mensaje)
        ).thenReturn(mensaje);

        mensajeService.marcarComoLeido(
                1L,
                10
        );

        assertTrue(mensaje.getLeido());

        verify(
                mensajeRepository,
                times(1)
        ).save(mensaje);
    }

    @Test
    void marcarComoLeido_noDebePermitirMarcarMensajePropio() {

        Mensaje mensaje =
                crearMensaje(
                        1L,
                        10,
                        "Mi propio mensaje"
                );

        when(
                mensajeRepository.findById(1L)
        ).thenReturn(Optional.of(mensaje));

        assertThrows(
                ReglaNegocioException.class,
                () -> mensajeService.marcarComoLeido(
                        1L,
                        10
                )
        );

        verify(
                mensajeRepository,
                never()
        ).save(any());
    }

    private Mensaje crearMensaje(
            Long id,
            Integer remitenteId,
            String contenido
    ) {

        Mensaje mensaje =
                new Mensaje();

        mensaje.setId(id);
        mensaje.setConversacion(conversacion);
        mensaje.setRemitenteId(remitenteId);
        mensaje.setContenido(contenido);
        mensaje.setLeido(false);

        return mensaje;
    }
 @Test void lecturaIdempotente(){var m=new Mensaje();m.setId(1L);m.setConversacion(conversacion);m.setRemitenteId(20);when(mensajeRepository.findById(1L)).thenReturn(Optional.of(m));mensajeService.marcarComoLeido(1L,10);mensajeService.marcarComoLeido(1L,10);verify(mensajeRepository,times(1)).save(m);}
 @Test void lecturaPorAjenoDenegada(){var m=new Mensaje();m.setId(1L);m.setConversacion(conversacion);m.setRemitenteId(20);when(mensajeRepository.findById(1L)).thenReturn(Optional.of(m));assertThrows(ReglaNegocioException.class,()->mensajeService.marcarComoLeido(1L,99));verify(mensajeRepository,never()).save(any());}
    @Test
    void publicacionOcurreSoloDespuesDelCommit() {
        var dto = new MensajeGuardar();
        dto.setConversacionId(1L);
        dto.setContenido("Hola");
        when(conversacionRepository.findById(1L)).thenReturn(Optional.of(conversacion));
        when(mensajeRepository.save(any(Mensaje.class))).thenAnswer(inv -> inv.getArgument(0));
        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            mensajeService.guardar(dto, 10);
            verifyNoInteractions(chatTiempoRealService);
            var callbacks = org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations();
            assertEquals(1, callbacks.size());
            callbacks.forEach(org.springframework.transaction.support.TransactionSynchronization::afterCommit);
            verify(chatTiempoRealService, times(1)).publicarMensaje(any(MensajeSalida.class));
        } finally {
            org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void mensajeHistoricoSinTipoSeExponeComoTexto() {
        Mensaje historico = crearMensaje(1L, 20, "Anterior");
        historico.setTipo(null);
        when(conversacionRepository.findById(1L)).thenReturn(Optional.of(conversacion));
        when(mensajeRepository.visibles(1L, 10)).thenReturn(List.of(historico));
        assertEquals(com.connectaoficios.api.enums.TipoMensaje.TEXT,
                mensajeService.obtenerPorConversacion(1L, 10).get(0).getTipo());
    }
    @Test
    void rollbackNoPublica() {
        var dto = new MensajeGuardar(); dto.setConversacionId(1L); dto.setContenido("Hola");
        when(conversacionRepository.findById(1L)).thenReturn(Optional.of(conversacion));
        when(mensajeRepository.save(any(Mensaje.class))).thenAnswer(inv -> inv.getArgument(0));
        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            mensajeService.guardar(dto, 10);
            org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations().forEach(
                callback -> callback.afterCompletion(org.springframework.transaction.support.TransactionSynchronization.STATUS_ROLLED_BACK));
            verifyNoInteractions(chatTiempoRealService);
        } finally { org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization(); }
    }
}
