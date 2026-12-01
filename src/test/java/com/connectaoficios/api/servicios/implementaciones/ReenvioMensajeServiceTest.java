package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.enums.TipoMensaje;
import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.repositorios.*;
import com.connectaoficios.api.servicios.interfaces.*;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ReenvioMensajeServiceTest {
 IMensajeRepository mensajes=mock(IMensajeRepository.class); IConversacionRepository conversaciones=mock(IConversacionRepository.class); IAdjuntoMensajeRepository adjuntos=mock(IAdjuntoMensajeRepository.class);
 IChatTiempoRealService broker=mock(IChatTiempoRealService.class); ExpoPushService push=mock(ExpoPushService.class); INotificacionService avisos=mock(INotificacionService.class);
 ReenvioMensajeService servicio=new ReenvioMensajeService(mensajes,conversaciones,adjuntos,broker,push,avisos);
 Conversacion chat(long id,int a,int b){var c=new Conversacion();c.setId(id);c.setClienteId(a);c.setTrabajadorId(b);return c;}
 @org.junit.jupiter.api.BeforeEach void visible(){lenient().when(mensajes.contarVisible(anyLong(),anyInt())).thenReturn(1L);}
 @Test void reenviaTextoYAdjuntosSinDuplicarArchivo(){
  var origen=new Mensaje();origen.setId(2L);origen.setConversacion(chat(1,1,2));origen.setTipo(TipoMensaje.IMAGE);origen.setContenido("pie");
  var a=new AdjuntoMensaje();a.setReferencia("recurso");a.setNombreOriginal("x.png");a.setMimeType("image/png");a.setTipoAdjunto(TipoMensaje.IMAGE);a.setTamanoBytes(12);origen.getAdjuntos().add(a);
  when(mensajes.bloquearPorId(2L)).thenReturn(Optional.of(origen));when(conversaciones.findById(3L)).thenReturn(Optional.of(chat(3,1,4)));when(conversaciones.bloquearPorId(3L)).thenReturn(Optional.of(chat(3,1,4)));
  when(mensajes.save(any())).thenAnswer(i->{Mensaje m=i.getArgument(0);m.setId(8L);return m;});when(adjuntos.save(any())).thenAnswer(i->{AdjuntoMensaje x=i.getArgument(0);x.setId(9L);return x;});
  TransactionSynchronizationManager.initSynchronization();try{var dto=servicio.reenviar(2L,3L,1);assertTrue(dto.isReenviado());assertEquals("pie",dto.getContenido());assertEquals(1,dto.getAdjuntos().size());verify(adjuntos).save(argThat(x->x.getReferencia().equals("recurso")));verifyNoInteractions(broker,push);TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);verify(broker).publicarMensaje(dto);}finally{TransactionSynchronizationManager.clearSynchronization();}
 }
 @Test void niegaOrigenYDestinoAjenos(){var origen=new Mensaje();origen.setConversacion(chat(1,1,2));when(mensajes.bloquearPorId(2L)).thenReturn(Optional.of(origen));assertThrows(RuntimeException.class,()->servicio.reenviar(2L,3L,5));when(conversaciones.findById(3L)).thenReturn(Optional.of(chat(3,6,7)));assertThrows(RuntimeException.class,()->servicio.reenviar(2L,3L,1));verify(mensajes,never()).save(any());}
 @Test void noReenviaMensajeEliminado(){var m=new Mensaje();m.setConversacion(chat(1,1,2));m.setEliminadoParaTodos(true);when(mensajes.bloquearPorId(2L)).thenReturn(Optional.of(m));assertThrows(RuntimeException.class,()->servicio.reenviar(2L,3L,1));verify(mensajes,never()).save(any());}
}
