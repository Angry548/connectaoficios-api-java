package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.repositorios.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReaccionMensajeServiceTest {
 IMensajeRepository mensajes=mock(IMensajeRepository.class);
 IReaccionMensajeRepository reacciones=mock(IReaccionMensajeRepository.class);
 ReaccionMensajeService servicio=new ReaccionMensajeService(mensajes,reacciones);
 Mensaje mensaje(){var c=new Conversacion();c.setClienteId(1);c.setTrabajadorId(2);var m=new Mensaje();m.setId(10L);m.setConversacion(c);return m;}
 @org.junit.jupiter.api.BeforeEach void visible(){lenient().when(mensajes.contarVisible(anyLong(),anyInt())).thenReturn(1L);}
 @Test void crearYCambiar(){
  var m=mensaje();when(mensajes.bloquearPorId(10L)).thenReturn(Optional.of(m));
  when(reacciones.save(any())).thenAnswer(i->i.getArgument(0));
  var primera=servicio.guardar(10L,1,"LOVE");assertEquals("LOVE",primera.emojiCodigo());
  var existente=new MensajeReaccion();existente.setMensaje(m);existente.setUsuarioId(1);existente.setEmojiCodigo("LOVE");
  when(reacciones.findByMensajeIdAndUsuarioId(10L,1)).thenReturn(Optional.of(existente));
  assertEquals("FIRE",servicio.guardar(10L,1,"FIRE").emojiCodigo());verify(reacciones,times(2)).save(any());
 }
 @Test void eliminar(){when(mensajes.bloquearPorId(10L)).thenReturn(Optional.of(mensaje()));var r=new MensajeReaccion();when(reacciones.findByMensajeIdAndUsuarioId(10L,1)).thenReturn(Optional.of(r));servicio.eliminar(10L,1);verify(reacciones).delete(r);}
 @Test void rechazaAjenoYCodigo(){when(mensajes.bloquearPorId(10L)).thenReturn(Optional.of(mensaje()));assertThrows(RuntimeException.class,()->servicio.guardar(10L,3,"LOVE"));assertThrows(RuntimeException.class,()->servicio.guardar(10L,1,"https://ejemplo.test"));verifyNoInteractions(reacciones);}
 @Test void eventoSoloDespuesDeCommit(){
  var broker=mock(com.connectaoficios.api.servicios.interfaces.IChatTiempoRealService.class);
  org.springframework.test.util.ReflectionTestUtils.setField(servicio,"broker",broker);
  var m=mensaje();m.getConversacion().setId(7L);when(mensajes.bloquearPorId(10L)).thenReturn(Optional.of(m));when(reacciones.save(any())).thenAnswer(inv->inv.getArgument(0));
  org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();try{
   servicio.guardar(10L,1,"LOVE");verifyNoInteractions(broker);
   org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations().forEach(org.springframework.transaction.support.TransactionSynchronization::afterCommit);
   verify(broker).publicarReaccion(7L,10L,1,"LOVE");
  }finally{org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();}
 }
}
