package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.repositorios.IMensajeRepository;
import com.connectaoficios.api.servicios.interfaces.IChatTiempoRealService;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class EliminarMensajeServiceTest {
 IMensajeRepository repo=mock(IMensajeRepository.class);IChatTiempoRealService broker=mock(IChatTiempoRealService.class);
 EliminarMensajeService service=new EliminarMensajeService(repo,broker);
 Mensaje mensaje(){var c=new Conversacion();c.setId(2L);c.setClienteId(1);c.setTrabajadorId(3);var m=new Mensaje();m.setId(4L);m.setConversacion(c);m.setRemitenteId(1);m.setContenido("privado");return m;}
 @Test void soloRemitenteYEventoTrasCommit(){var m=mensaje();when(repo.bloquearPorId(4L)).thenReturn(Optional.of(m));
  assertThrows(RuntimeException.class,()->service.eliminarParaTodos(4L,3));assertThrows(RuntimeException.class,()->service.eliminarParaTodos(4L,9));
  TransactionSynchronizationManager.initSynchronization();try{service.eliminarParaTodos(4L,1);assertTrue(m.isEliminadoParaTodos());assertEquals("",m.getContenido());assertNotNull(m.getFechaEliminacion());verifyNoInteractions(broker);TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);verify(broker).publicarMensaje(argThat(d->d.isEliminadoParaTodos()&&d.getContenido()==null&&d.getAdjuntos().isEmpty()));}finally{TransactionSynchronizationManager.clearSynchronization();}
 }
}
