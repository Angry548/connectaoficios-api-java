package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.repositorios.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class VisibilidadChatServiceTest {
 IMensajeRepository mensajes=mock(IMensajeRepository.class); IConversacionRepository conversaciones=mock(IConversacionRepository.class);
 IMensajeOcultoRepository ocultos=mock(IMensajeOcultoRepository.class); IEstadoChatUsuarioRepository estados=mock(IEstadoChatUsuarioRepository.class);
 VisibilidadChatService servicio=new VisibilidadChatService(mensajes,conversaciones,ocultos,estados);
 Conversacion chat(){var c=new Conversacion();c.setId(1L);c.setClienteId(10);c.setTrabajadorId(20);return c;}
 @Test void ocultarEsIndividualYRechazaAjeno(){var m=new Mensaje();m.setId(4L);m.setConversacion(chat());when(mensajes.bloquearPorId(4L)).thenReturn(Optional.of(m));assertThrows(RuntimeException.class,()->servicio.ocultar(4L,99));servicio.ocultar(4L,10);verify(ocultos).save(argThat(o->o.getMensaje()==m&&o.getUsuarioId()==10));}
 @Test void vaciarGuardaUnSoloMarcador(){var c=chat();when(conversaciones.bloquearPorId(1L)).thenReturn(Optional.of(c));when(mensajes.ultimoId(1L)).thenReturn(42L);servicio.vaciar(1L,10);verify(estados).save(argThat(e->e.getUsuarioId()==10&&e.getOcultarHastaMensajeId()==42L));assertThrows(RuntimeException.class,()->servicio.vaciar(1L,99));}
}
