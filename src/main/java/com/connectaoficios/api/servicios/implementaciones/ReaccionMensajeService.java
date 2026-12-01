package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.mensaje.ReaccionSalida;
import com.connectaoficios.api.excepciones.RecursoNoEncontradoException;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.modelos.Mensaje;
import com.connectaoficios.api.modelos.MensajeReaccion;
import com.connectaoficios.api.repositorios.IMensajeRepository;
import com.connectaoficios.api.repositorios.IReaccionMensajeRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReaccionMensajeService {
 private static final Set<String> CODIGOS=Set.of("LOVE","LAUGH","WOW","SAD","THANKS","FIRE");
 private final IMensajeRepository mensajes;
 private final IReaccionMensajeRepository reacciones;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private com.connectaoficios.api.servicios.interfaces.IChatTiempoRealService broker;
 public ReaccionMensajeService(IMensajeRepository mensajes,IReaccionMensajeRepository reacciones){this.mensajes=mensajes;this.reacciones=reacciones;}
 private Mensaje autorizar(Long id,Integer usuario,boolean bloquear){
  Mensaje m=(bloquear?mensajes.bloquearPorId(id):mensajes.findById(id)).orElseThrow(()->new RecursoNoEncontradoException("Mensaje no encontrado"));
  var c=m.getConversacion();
  if(usuario==null || (!usuario.equals(c.getClienteId()) && !usuario.equals(c.getTrabajadorId()))) throw new ReglaNegocioException("El usuario no pertenece a esta conversacion");
  if(mensajes.contarVisible(id,usuario)==0||m.isEliminadoParaTodos())throw new ReglaNegocioException("El mensaje fue eliminado");
  return m;
 }
 @Transactional public ReaccionSalida guardar(Long id,Integer usuario,String codigo){
  if(codigo==null||!CODIGOS.contains(codigo))throw new ReglaNegocioException("Codigo de reaccion no permitido");
  Mensaje m=autorizar(id,usuario,true);
  MensajeReaccion r=reacciones.findByMensajeIdAndUsuarioId(id,usuario).orElseGet(()->{var nueva=new MensajeReaccion();nueva.setMensaje(m);nueva.setUsuarioId(usuario);return nueva;});
  r.setEmojiCodigo(codigo);r.setFechaCreacion(LocalDateTime.now());ReaccionSalida resultado=salida(reacciones.save(r));publicarDespuesDelCommit(m,id,usuario,codigo);return resultado;
 }
 @Transactional public void eliminar(Long id,Integer usuario){Mensaje m=autorizar(id,usuario,true);reacciones.findByMensajeIdAndUsuarioId(id,usuario).ifPresent(r->{reacciones.delete(r);publicarDespuesDelCommit(m,id,usuario,null);});}
 private void publicarDespuesDelCommit(Mensaje m,Long id,Integer usuario,String codigo){
  Long conversacionId=m.getConversacion().getId();
  if(broker!=null && org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive())
   org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){@Override public void afterCommit(){try{broker.publicarReaccion(conversacionId,id,usuario,codigo);}catch(RuntimeException ignored){}}});
 }
 @Transactional(readOnly=true) public List<ReaccionSalida> consultar(Long id,Integer usuario){autorizar(id,usuario,false);return reacciones.findByMensajeIdOrderByIdAsc(id).stream().map(ReaccionMensajeService::salida).toList();}
 public static ReaccionSalida salida(MensajeReaccion r){return new ReaccionSalida(r.getUsuarioId(),r.getEmojiCodigo(),r.getFechaCreacion());}
}
