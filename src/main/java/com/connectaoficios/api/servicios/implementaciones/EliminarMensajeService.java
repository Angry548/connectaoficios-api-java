package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.dtos.mensaje.MensajeSalida;
import com.connectaoficios.api.excepciones.*;
import com.connectaoficios.api.modelos.Mensaje;
import com.connectaoficios.api.repositorios.IMensajeRepository;
import com.connectaoficios.api.servicios.interfaces.IChatTiempoRealService;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
@Service
public class EliminarMensajeService {
 private final IMensajeRepository repo; private final IChatTiempoRealService broker;
 public EliminarMensajeService(IMensajeRepository repo,IChatTiempoRealService broker){this.repo=repo;this.broker=broker;}
 @Transactional public void eliminarParaTodos(Long id,Integer usuario){
  Mensaje m=repo.bloquearPorId(id).orElseThrow(()->new RecursoNoEncontradoException("Mensaje no encontrado"));var c=m.getConversacion();
  if(usuario==null||(!usuario.equals(c.getClienteId())&&!usuario.equals(c.getTrabajadorId()))||!usuario.equals(m.getRemitenteId()))throw new ReglaNegocioException("No puede eliminar este mensaje");
  if(m.isEliminadoParaTodos())return;
  m.setEliminadoParaTodos(true);m.setFechaEliminacion(LocalDateTime.now());m.setContenido("");repo.save(m);
  MensajeSalida dto=new MensajeSalida();dto.setId(m.getId());dto.setConversacionId(c.getId());dto.setRemitenteId(m.getRemitenteId());dto.setFechaEnvio(m.getFechaEnvio());dto.setTipo(m.getTipo());dto.setLeido(m.getLeido());dto.setReenviado(m.isReenviado());dto.setEliminadoParaTodos(true);
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){try{broker.publicarMensaje(dto);}catch(RuntimeException ignored){}}});
 }
}
