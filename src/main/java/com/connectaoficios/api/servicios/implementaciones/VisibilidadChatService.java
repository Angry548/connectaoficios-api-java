package com.connectaoficios.api.servicios.implementaciones;
import com.connectaoficios.api.excepciones.*;
import com.connectaoficios.api.modelos.*;
import com.connectaoficios.api.repositorios.*;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class VisibilidadChatService {
 private final IMensajeRepository mensajes;private final IConversacionRepository conversaciones;private final IMensajeOcultoRepository ocultos;private final IEstadoChatUsuarioRepository estados;
 public VisibilidadChatService(IMensajeRepository mensajes,IConversacionRepository conversaciones,IMensajeOcultoRepository ocultos,IEstadoChatUsuarioRepository estados){this.mensajes=mensajes;this.conversaciones=conversaciones;this.ocultos=ocultos;this.estados=estados;}
 private void autorizar(Conversacion c,Integer u){if(u==null||(!u.equals(c.getClienteId())&&!u.equals(c.getTrabajadorId())))throw new ReglaNegocioException("El usuario no pertenece a esta conversacion");}
 @Transactional public void ocultar(Long id,Integer usuario){
  Mensaje m=mensajes.bloquearPorId(id).orElseThrow(()->new RecursoNoEncontradoException("Mensaje no encontrado"));autorizar(m.getConversacion(),usuario);
  if(!ocultos.existsByMensajeIdAndUsuarioId(id,usuario)){var o=new MensajeOculto();o.setMensaje(m);o.setUsuarioId(usuario);ocultos.save(o);}
 }
 @Transactional public void vaciar(Long id,Integer usuario){
  Conversacion c=conversaciones.bloquearPorId(id).orElseThrow(()->new RecursoNoEncontradoException("Conversacion no encontrada"));autorizar(c,usuario);
  long hasta=mensajes.ultimoId(id);var estado=estados.findByConversacionIdAndUsuarioId(id,usuario).orElseGet(()->{var e=new EstadoChatUsuario();e.setConversacion(c);e.setUsuarioId(usuario);return e;});
  estado.setOcultarHastaMensajeId(hasta);estado.setFechaActualizacion(LocalDateTime.now());estados.save(estado);
 }
}
