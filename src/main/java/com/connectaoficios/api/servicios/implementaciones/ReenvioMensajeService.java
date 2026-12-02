package com.connectaoficios.api.servicios.implementaciones;

import com.connectaoficios.api.dtos.mensaje.MensajeSalida;
import com.connectaoficios.api.excepciones.RecursoNoEncontradoException;
import com.connectaoficios.api.excepciones.ReglaNegocioException;
import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.repositorios.*;
import com.connectaoficios.api.servicios.interfaces.*;
import java.util.ArrayList;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ReenvioMensajeService {
 private final IMensajeRepository mensajes;
 private final IConversacionRepository conversaciones;
 private final IAdjuntoMensajeRepository adjuntos;
 private final IChatTiempoRealService broker;
 private final ExpoPushService push;
 private final INotificacionService notificaciones;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private EnlaceMensajeService enlaces;
 public ReenvioMensajeService(IMensajeRepository mensajes,IConversacionRepository conversaciones,IAdjuntoMensajeRepository adjuntos,IChatTiempoRealService broker,ExpoPushService push,INotificacionService notificaciones){this.mensajes=mensajes;this.conversaciones=conversaciones;this.adjuntos=adjuntos;this.broker=broker;this.push=push;this.notificaciones=notificaciones;}
 private void autorizar(Conversacion c,Integer usuario){if(usuario==null||(!usuario.equals(c.getClienteId())&&!usuario.equals(c.getTrabajadorId())))throw new ReglaNegocioException("El usuario no pertenece a esta conversacion");}
 @Transactional public MensajeSalida reenviar(Long origenId,Long destinoId,Integer usuario){
  Mensaje origen=mensajes.bloquearPorId(origenId).orElseThrow(()->new RecursoNoEncontradoException("Mensaje no encontrado"));
  autorizar(origen.getConversacion(),usuario);
  if(mensajes.contarVisible(origenId,usuario)==0||origen.isEliminadoParaTodos())throw new ReglaNegocioException("El mensaje fue eliminado");
  Conversacion destino=conversaciones.findById(destinoId).orElseThrow(()->new RecursoNoEncontradoException("Conversacion no encontrada"));
  autorizar(destino,usuario);
  destino=conversaciones.bloquearPorId(destinoId).orElseThrow(()->new RecursoNoEncontradoException("Conversacion no encontrada"));
  Mensaje copia=new Mensaje();copia.setConversacion(destino);copia.setRemitenteId(usuario);copia.setTipo(origen.getTipo());copia.setContenido(origen.getContenido());copia.setReenviado(true);copia=mensajes.save(copia);
  if(enlaces!=null && copia.getTipo()==com.connectaoficios.api.enums.TipoMensaje.TEXT) enlaces.guardar(copia);
  var salidaAdjuntos=new ArrayList<com.connectaoficios.api.dtos.mensaje.AdjuntoSalida>();
  for(AdjuntoMensaje a:origen.getAdjuntos()){
   AdjuntoMensaje nuevo=new AdjuntoMensaje();nuevo.setMensaje(copia);nuevo.setNombreOriginal(a.getNombreOriginal());nuevo.setMimeType(a.getMimeType());nuevo.setTamanoBytes(a.getTamanoBytes());nuevo.setTipoAdjunto(a.getTipoAdjunto());nuevo.setReferencia(a.getReferencia());salidaAdjuntos.add(AdjuntoChatService.dto(adjuntos.save(nuevo)));
  }
  MensajeSalida salida=new MensajeSalida();salida.setId(copia.getId());salida.setConversacionId(destino.getId());salida.setRemitenteId(usuario);salida.setContenido(copia.getContenido());salida.setTipo(copia.getTipo());salida.setFechaEnvio(copia.getFechaEnvio());salida.setLeido(copia.getLeido());salida.setReenviado(true);salida.setAdjuntos(salidaAdjuntos);
  Integer receptor=usuario.equals(destino.getClienteId())?destino.getTrabajadorId():destino.getClienteId();
  var aviso=new com.connectaoficios.api.dtos.notificacion.NotificacionGuardar();aviso.setUsuarioDestinoId(receptor);aviso.setTipo("NUEVO_MENSAJE");aviso.setTitulo("Nuevo mensaje");aviso.setMensaje("Tienes un nuevo mensaje");aviso.setReferenciaId(destino.getId());notificaciones.guardar(aviso);
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){try{broker.publicarMensaje(salida);}catch(RuntimeException ignored){}try{push.enviar(receptor,salida);}catch(RuntimeException ignored){}}});
  return salida;
 }
}
